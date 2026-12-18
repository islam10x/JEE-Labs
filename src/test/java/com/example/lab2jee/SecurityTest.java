package com.example.lab2jee;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SecurityTest extends ApiTest {
    static final String BOOK = "{\"title\":\"Neuromancer\",\"author\":\"William Gibson\",\"isbn\":\"9780441569595\"}";

    @Test
    void anonymousPostIs401() throws Exception {
        assertEquals(401, post("/books", BOOK, null).statusCode());
    }

    @Test
    void studentCannotAddBooks403() throws Exception {
        assertEquals(403, post("/books", BOOK, "student").statusCode());
    }

    @Test
    void librarianCanAddBooks201() throws Exception {
        assertEquals(201, post("/books", BOOK, "librarian").statusCode());
    }

    @Test
    void studentCanBorrow201() throws Exception {
        long book = createBook();
        long member = createMember("student");
        assertEquals(201, post("/loans", loanJson(book, member), "student").statusCode());
    }
}
