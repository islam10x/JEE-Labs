package com.example.lab2jee.repository;

import com.example.lab2jee.domain.Book;
import jakarta.data.repository.CrudRepository;
import jakarta.data.repository.Repository;

@Repository
public interface Books extends CrudRepository<Book, Long> {
}
