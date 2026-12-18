package com.example.lab2jee.service;

import com.example.lab2jee.domain.Book;
import com.example.lab2jee.domain.Loan;
import com.example.lab2jee.domain.Member;
import com.example.lab2jee.messaging.LoanEvents;
import com.example.lab2jee.repository.Books;
import com.example.lab2jee.repository.Loans;
import com.example.lab2jee.repository.Members;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.security.enterprise.SecurityContext;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.WebApplicationException;

import java.time.Clock;
import java.time.Instant;

@RequestScoped
public class LoanService {
    @Inject Books books;
    @Inject Members members;
    @Inject Loans loans;
    @Inject Clock clock;
    @Inject LoanEvents loanEvents;
    @Inject SecurityContext securityContext;

    // No more synchronized block: the @Version column on Book makes sure only one
    // of several parallel requests can flip "available" to false.
    @Transactional
    public Loan borrow(long bookId, long memberId) {
        return doBorrow(bookId, memberId);
    }

    // Rollback demo only (see DemoResource). Does the full borrow, then fails.
    // Without rollbackOn, the checked exception would COMMIT the half-done work.
    @Transactional(rollbackOn = SimulatedFailure.class)
    public Loan borrowThenFail(long bookId, long memberId, boolean checked) throws SimulatedFailure {
        doBorrow(bookId, memberId);
        if (checked) {
            throw new SimulatedFailure("simulated checked failure after the book update");
        }
        throw new IllegalStateException("simulated crash after the book update");
    }

    @Transactional
    public Loan giveBack(long loanId) {
        Loan loan = loans.findById(loanId)
                .orElseThrow(() -> new WebApplicationException("Loan not found", 404));

        checkCallerMayReturn(loan);

        if (loan.isReturned()) {
            throw new LoanConflictException("Loan has already been returned");
        }

        Book book = books.findById(loan.getBookId())
                .orElseThrow(() -> new WebApplicationException("Loan's book no longer exists", 404));

        loan.setReturnedAt(Instant.now(clock));
        loans.update(loan);
        book.setAvailable(true);
        books.update(book);
        return loan;
    }

    private Loan doBorrow(long bookId, long memberId) {
        Book book = books.findById(bookId)
                .orElseThrow(() -> new WebApplicationException("Book not found", 404));
        Member member = members.findById(memberId)
                .orElseThrow(() -> new WebApplicationException("Member not found", 404));

        if (!book.isAvailable()) {
            throw new LoanConflictException("Book is already on loan");
        }

        book.setAvailable(false);
        books.update(book); // fails with an optimistic lock error if someone else was faster

        Loan loan = loans.insert(new Loan(book.getId(), member.getId(), Instant.now(clock)));
        loanEvents.loanCreated(loan); // only delivered if the transaction commits
        return loan;
    }

    // programmatic rule: a MEMBER can only return their own loan, STAFF can return any loan
    private void checkCallerMayReturn(Loan loan) {
        if (securityContext.isCallerInRole("STAFF")) {
            return;
        }
        String caller = securityContext.getCallerPrincipal().getName();
        Member member = members.findById(loan.getMemberId()).orElse(null);
        if (member == null || !member.getName().equalsIgnoreCase(caller)) {
            throw new ForbiddenException("Only staff can return a loan for someone else");
        }
    }
}
