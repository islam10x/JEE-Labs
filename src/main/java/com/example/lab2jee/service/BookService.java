package com.example.lab2jee.service;

import com.example.lab2jee.repository.Books;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
@Logged
public class BookService {
    private Books repository;
    protected BookService() {} // required by the proxy (Chapter 2, part 3.2)
    @Inject
    public BookService(Books repository) { this.repository = repository; }
}
