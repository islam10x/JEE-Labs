# Lab 3 notes

## Opening questions

1. Only the repository layer (JPA / Jakarta Data) should know about SQL. The REST resources and the services should not; they only call repository methods.
2. Make the code fail on purpose after a write (here: after `book.setAvailable(false)`), then read the data again in the test. If the book is still available, the write was rolled back.
3. Exactly 1 loan. The other 9 requests should get a `409 Conflict`, not a 201 and not a 500.

## How to run it

1. `docker compose up -d postgres`
2. Copy `src/main/resources/users.properties.example` to `users.properties` and pick your own passwords (that file is in `.gitignore`).
3. WildFly setup (already done on my machine, WildFly 41.0.1 in Downloads):
   - `wildfly-setup.cli` applied to `standalone-full.xml` (two settings, see "Problems I hit" below)
   - system property `library.demo=true` in `standalone-full.xml` (turns on the rollback demo endpoint; only for this lab)
   - `bin/standalone.conf.bat` boots `standalone-full.xml` by default (`-Djboss.server.default.config=standalone-full.xml`), so the normal IntelliJ run config starts the JMS profile without changes. `DB_HOST` is not needed locally because it defaults to `localhost`.
   - Backups of the original files: `*.before-lab3` next to them.
4. Start the normal **WildFly** run configuration in IntelliJ. The log must say `Server configuration file in use: standalone-full.xml`.
5. Run the tests (`LibraryContractTest`, `LoanConcurrencyTest`, `RollbackTest`, `SecurityTest`). They call the running server. If your context root is not `/Lab2JEE-1.0-SNAPSHOT`, pass `-DbaseUrl=http://localhost:8080/<root>/api`.

Full docker version: `mvnw package`, then `docker compose up -d --build`.

## Part A: persistence

- `Book`, `Member`, `Loan` are now `@Entity` classes. `Book` has `@Version long version`. `NewBook`, `NewMember`, `NewLoan` stay records.
- `Loan` keeps `bookId` / `memberId` as plain columns (not `@ManyToOne`), so the JSON looks the same as in Lab 2.
- Repositories: `Books`, `Members`, `Loans` are Jakarta Data `@Repository` interfaces extending `CrudRepository`. The in-memory repositories are deleted.
- `persistence.xml` points to the datasource with one line: `<jta-data-source>java:app/jdbc/LibraryDS</jta-data-source>`.
- **Why `drop-and-create` is dangerous in production:** every deploy or server restart drops all tables, so all real data is gone. Production uses migrations (Flyway/Liquibase) or `none`.

### Evidence

All 8 Lab 2 tests pass again (plus the 7 new ones):

```
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0 -- in com.example.lab2jee.LibraryContractTest
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- in com.example.lab2jee.LoanConcurrencyTest
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0 -- in com.example.lab2jee.RollbackTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0 -- in com.example.lab2jee.SecurityTest
[INFO] Tests run: 15, Failures: 0, Errors: 0, Skipped: 0
```

Rows in the database, after `docker compose restart postgres` (NOT `down`):

```
docker compose exec postgres psql -U library -c "select id, title, available, version from book order by id limit 5"
 id | title | available | version
----+-------+-----------+---------
  1 | Dune  | t         |       2
  2 | Dune  | t         |       0
  3 | Dune  | t         |       0
  4 | Dune  | f         |       1
  5 | Dune  | f         |       1
```

`restart` only stops and starts the same container, so its data directory stays. `down` removes the container, and the data with it (there is no named volume).

Note: right after a postgres restart, the app's pooled connections are dead (`This connection has been closed`). WildFly gives a datasource defined inside the application no connection validation, so the pool does not notice. That is why the restart proof above uses psql. Redeploying fixes the pool, but with `drop-and-create` it also empties the tables.

## Part B: transactions, concurrency, messaging

### Rollback test

`LoanService.borrowThenFail` does the full borrow (book set to unavailable, loan inserted, JMS event sent) and then throws. I made it fail at the very end instead of just before the loan insert, so one test proves that all three steps get rolled back. It is called by `POST /api/demo/borrow-then-fail`, which returns 404 unless WildFly runs with `-Dlibrary.demo=true`, so it never does anything in a real deployment.

`RollbackTest` checks that after the 500 the book is still `"available":true`.

### Checked exception experiment

First without `rollbackOn` (plain `@Transactional`), calling the demo with `?checked=true`:

```
simulated checked failure after the book update -> HTTP 500
GET /books/1 -> {"author":"Test","available":false,"id":1,...,"version":1}
INFO [LoanEventListener] received: loan 1 created: book 1 -> member 1

 id |  title  | available | version          id | bookid | memberid | returnedat
  1 | Checked | f         |       1           1 |      1 |        1 |
```

The client got an error, but the transaction was **committed**: the book is unavailable, the loan row exists and the JMS message was even delivered. By default `@Transactional` only rolls back on unchecked exceptions (`RuntimeException`, `Error`); a checked exception commits.

Fix: `@Transactional(rollbackOn = SimulatedFailure.class)`. After that, the same call leaves the book available, with no loan row and no message (that is `RollbackTest.checkedExceptionAlsoRollsBackThanksToRollbackOn`).

### Concurrency (10 parallel loans)

```
statuses: [409, 201, 409, 409, 409, 409, 409, 409, 409, 409]
```

Exactly one 201. All 10 requests read the book with `version = 0` and `available = true`. Each one runs `UPDATE book SET available=false, version=1 WHERE id=? AND version=0`. The first one to commit changes the row. For the others the `WHERE version = 0` matches 0 rows, Hibernate throws `StaleStateException`, Jakarta Data wraps it as `OptimisticLockingFailureException`, and `OptimisticLockMapper` turns that into 409. Requests that start after the commit already see `available = false` and get a `LoanConflictException`, which `LoanConflictMapper` also maps to 409.

The old `synchronized (books)` block from Lab 2 is gone. It only worked inside one JVM; the version check works in the database.

### JMS

What I had to change:
- Run WildFly with `standalone-full.xml`, because `standalone.xml` is the Web Profile and has no JMS broker (ActiveMQ Artemis) and no MDBs. In IntelliJ: Run > Edit Configurations > WildFly > Server configuration. In the Dockerfile: `-c standalone-full.xml`.
- In the pom, switch `jakarta.jakartaee-web-api` to `jakarta.jakartaee-api` (full platform), otherwise `jakarta.jms` and `@MessageDriven` do not compile.
- The queue is created by `@JMSDestinationDefinition` on `LoanEventListener` (`java:/jms/queue/LoanQueue`), so no server config was needed for the queue.

`LoanEvents` sends with the injected `JMSContext`, which joins the JTA transaction, so the message only leaves when the transaction commits.

### The three log excerpts (Checkpoint B)

**(a) Message delivered on success.** After a successful loan, the listener logs it:

```
10:16:11,590 INFO  [com.example.lab2jee.messaging.LoanEventListener] (Thread-15 (activemq-client-global)) received: loan 1 created: book 1 -> member 2
10:16:12,041 INFO  [com.example.lab2jee.messaging.LoanEventListener] (Thread-16 (activemq-client-global)) received: loan 2 created: book 4 -> member 3
10:16:12,816 INFO  [com.example.lab2jee.messaging.LoanEventListener] (Thread-17 (activemq-client-global)) received: loan 3 created: book 5 -> member 5
10:16:13,624 INFO  [com.example.lab2jee.messaging.LoanEventListener] (Thread-12 (activemq-client-global)) received: loan 6 created: book 8 -> member 8
```

**(b) No message on rollback.** Loans 4 and 5 were the two rollback-test attempts. Their ids were used up, but there is no `received: loan 4` or `loan 5` line above, and no row in the table either:

```
 id | bookid | memberid
----+--------+----------
  1 |      1 |        2
  2 |      4 |        3
  3 |      5 |        5
  6 |      8 |        8
```

**(c) Managed executor with virtual threads.** The fake 500 ms e-mail runs on `@ManagedExecutorDefinition(name = "java:app/concurrent/EmailExecutor", virtual = true)`:

```
10:16:12,108 INFO  [LoanEventListener] (EE-ManagedExecutorService-...-EmailExecutor-Thread-1) e-mail sent for [loan 1 created: book 1 -> member 2], isVirtual() = false
```

It prints **false**. In Jakarta Concurrency 3.1, `virtual = true` is only a hint, and WildFly 41 does not implement it yet (its concurrency module has no virtual-thread code), so it falls back to normal platform threads. The work still runs off the request thread (500 ms after the message). On a runtime that supports it (e.g. GlassFish 8), the same annotation gives `true`.

### Learn by breaking

| Break | What happened |
|---|---|
| Removed `@Version` from `Book` | Ran the test 3 times: `statuses: [201, 201, 201, 201, 201, 201, 201, 201, 201, 201]` every time, and 10 loan rows for one book. Even worse than two 201s. The guarantee that died is "one copy, one loan" (consistency under concurrent access). Without a version column the UPDATE has no condition, so every request "wins". |
| Call `giveBack` from inside `borrow` (same class) | I put `@Transactional(REQUIRES_NEW)` on `giveBack` and logged the transaction key in both methods. Same transaction: `borrow runs in tx 0:ffffc0a801ce:229cf49a:6b24ff45:20` / `giveBack runs in tx 0:ffffc0a801ce:229cf49a:6b24ff45:20`. The POST returned 201 with `returnedAt` already set. A call through `this` does not go through the CDI proxy, so the `REQUIRES_NEW` was simply ignored. With a real new transaction it would not even have seen the uncommitted loan. |
| Wrap the body in `try { ... } catch (Exception e) { log(e); }` | I did it in `borrowThenFail` (the borrow with the crash at the end). Result: `WARNING swallowed: simulated crash after the book update`, the client got **200** `no failure?`, the book stayed `available = f` with a loan row, and the listener even logged `received: loan 1 created`. The container saw a normal return and committed everything. This is the "production incident" from Chapter 1: the failure is hidden and the half-done work is saved. |

## Part C: security

- `SecurityConfig`: `@BasicAuthenticationMechanismDefinition(realmName = "library")`. This is the mechanism: *how do we get the credentials?* (from the `Authorization: Basic` header).
- `LocalIdentityStore`: an in-memory identity store. It answers *who is this and which groups do they have?* Users and groups are in the code (`librarian` = STAFF, `student` = MEMBER). The passwords are read from `users.properties`, which is git-ignored; `users.properties.example` is committed instead. I did not use `@InMemoryIdentityStoreDefinition` because there the passwords would sit in the Java code, which goes into Git.
- Declarative rules in `web.xml`: GET is public (no constraint lists GET). POST/PUT/DELETE on `/api/books/*` need STAFF, POST on `/api/members/*` needs STAFF (my choice: the sheet says nothing about members), and POST on `/api/loans/*` needs MEMBER or STAFF.
- Programmatic rule in `LoanService.giveBack`: a MEMBER can only return their own loan (the member's name must match the login name), STAFF can return any loan. This cannot be written in `web.xml`, because it depends on data (who owns the loan), not only on the URL and the role.
- 401 = we don't know who you are (no or wrong password). 403 = we know who you are, but your role is not allowed.

Tests (`SecurityTest`): anonymous POST book → 401, student POST book → 403, librarian POST book → 201, student borrows → 201. All green.

## Problems I hit (and the fix)

1. **`Members` repository not injectable** (`WELD-001408 Unsatisfied dependencies for type Members`). The build printed `repository method cannot be implemented (skipping whole repository)`: Hibernate's processor does not support `findByEmailIgnoreCase`. I replaced it with `@Query("where lower(email) = lower(:email)")`. Also needed: `hibernate-processor` as an annotation processor and `hibernate-core` as `provided`, because WildFly's Jakarta Data repositories are generated at build time.
2. **Every logged-in request returned 500 `ELY01177: Authorization failed`.** WildFly's default security domain has `integrated-jaspi=true`, so after our identity store accepted the user, Elytron also looked them up in its own ApplicationRealm and failed. Fix: `integrated-jaspi=false` (in `wildfly-setup.cli` and in the Dockerfile).
3. **The container could not reach the database** (`Connection to localhost:5432 refused`, even with `DB_HOST=postgres`). WildFly 41 never resolves `${...}` inside `@DataSourceDefinition` (checked in its code: that annotation processor ignores the property replacer). So I moved the same datasource into `web.xml` as `<data-source>` and turned on `spec-descriptor-property-replacement`. Now `${env.DB_HOST:localhost}` works: localhost from IntelliJ, postgres in Compose.

## Deliverable answers

1. **Jakarta Data features used:** `@Repository`, `CrudRepository` (`findById`, `findAll`, `insert`, `update`, `deleteById`), and one `@Query` in JDQL. No fallback to a hand-written EntityManager repository; it works on WildFly 41 with the Hibernate processor at build time.
2. **Checked-exception experiment:** a checked exception commits by default (book stuck unavailable, loan row, message sent). `rollbackOn` fixes it.
3. **For JMS:** `standalone-full.xml` instead of `standalone.xml` (Web Profile has no JMS), the full `jakartaee-api` dependency, and `@JMSDestinationDefinition` for the queue.
4. **10 parallel requests:** as I guessed in the opening answers, one 201 and nine 409. Only one won because of `@Version`: the UPDATE has `WHERE version = 0`, and after the first commit that matches no row. Without `@Version`, all 10 won.
5. **Log excerpts:** see "The three log excerpts" above.
