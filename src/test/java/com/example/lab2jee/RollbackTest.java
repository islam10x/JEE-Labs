package com.example.lab2jee;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

// Needs WildFly started with -Dlibrary.demo=true (otherwise the demo endpoint is a 404).
class RollbackTest extends ApiTest {
    long book;
    long member;

    @BeforeEach
    void setUp() throws Exception {
        book = createBook();
        member = createMember("Frank");
    }

    static void demoMustBeEnabled(int status) {
        assumeTrue(status != 404, "demo endpoint disabled, start WildFly with -Dlibrary.demo=true");
    }

    @Test
    void runtimeExceptionRollsBackTheBookUpdate() throws Exception {
        var res = post("/demo/borrow-then-fail", loanJson(book, member), null);
        demoMustBeEnabled(res.statusCode());
        assertEquals(500, res.statusCode());
        // the book was set to unavailable inside the transaction, but that got rolled back
        assertTrue(get("/books/" + book).body().contains("\"available\":true"));
    }

    @Test
    void checkedExceptionAlsoRollsBackThanksToRollbackOn() throws Exception {
        var res = post("/demo/borrow-then-fail?checked=true", loanJson(book, member), null);
        demoMustBeEnabled(res.statusCode());
        assertEquals(500, res.statusCode());
        assertTrue(get("/books/" + book).body().contains("\"available\":true"));
    }
}
