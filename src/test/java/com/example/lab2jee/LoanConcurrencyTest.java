package com.example.lab2jee;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LoanConcurrencyTest extends ApiTest {

    @Test
    void tenParallelLoansOnlyOneWins() throws Exception {
        long book = createBook();
        long member = createMember("Eve");

        List<Callable<Integer>> calls = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            calls.add(() -> post("/loans", loanJson(book, member), "librarian").statusCode());
        }

        List<Integer> statuses = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(10)) {
            for (Future<Integer> f : pool.invokeAll(calls)) {
                statuses.add(f.get());
            }
        }
        System.out.println("statuses: " + statuses);

        assertEquals(1, statuses.stream().filter(s -> s == 201).count(), "exactly one 201");
        assertEquals(9, statuses.stream().filter(s -> s == 409).count(), "nine 409");
    }
}
