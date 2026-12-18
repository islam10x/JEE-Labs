package com.example.lab2jee;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

// The 8 contract tests from Lab 2, now with the librarian logged in for the writes.
class LibraryContractTest extends ApiTest {

    @Test
    void createBookReturns201WithLocation() throws Exception {
        var res = post("/books",
                "{\"title\":\"Dune\",\"author\":\"Frank Herbert\",\"isbn\":\"9780441172719\"}", "librarian");
        assertEquals(201, res.statusCode());
        assertTrue(res.headers().firstValue("Location").isPresent());
        assertTrue(res.body().contains("\"available\":true"));
    }

    @Test
    void createdBookCanBeReadBack() throws Exception {
        long id = createBook();
        var res = get("/books/" + id);
        assertEquals(200, res.statusCode());
        assertEquals(id, idOf(res.body()));
    }

    @Test
    void unknownBookIs404() throws Exception {
        assertEquals(404, get("/books/999999").statusCode());
    }

    @Test
    void invalidBookIs400() throws Exception {
        var res = post("/books", "{\"title\":\"\",\"author\":\"x\",\"isbn\":\"123\"}", "librarian");
        assertEquals(400, res.statusCode());
    }

    @Test
    void createMemberReturns201() throws Exception {
        var res = post("/members", "{\"name\":\"Ada\",\"email\":\"ada" + System.nanoTime() + "@campus.test\"}", "librarian");
        assertEquals(201, res.statusCode());
    }

    @Test
    void duplicateEmailIs409() throws Exception {
        String body = "{\"name\":\"Bob\",\"email\":\"bob" + System.nanoTime() + "@campus.test\"}";
        assertEquals(201, post("/members", body, "librarian").statusCode());
        assertEquals(409, post("/members", body, "librarian").statusCode());
    }

    @Test
    void borrowAndReturnABook() throws Exception {
        long book = createBook();
        long member = createMember("Carla");

        var loan = post("/loans", loanJson(book, member), "librarian");
        assertEquals(201, loan.statusCode());
        assertTrue(get("/books/" + book).body().contains("\"available\":false"));

        var back = post("/loans/" + idOf(loan.body()) + "/return", null, "librarian");
        assertEquals(200, back.statusCode());
        assertTrue(get("/books/" + book).body().contains("\"available\":true"));
    }

    @Test
    void borrowingABookOnLoanIs409() throws Exception {
        long book = createBook();
        long member = createMember("Dan");
        assertEquals(201, post("/loans", loanJson(book, member), "librarian").statusCode());
        assertEquals(409, post("/loans", loanJson(book, member), "librarian").statusCode());
    }
}
