package com.example.lab2jee.repository;

import com.example.lab2jee.domain.Loan;
import jakarta.data.repository.CrudRepository;
import jakarta.data.repository.Repository;

@Repository
public interface Loans extends CrudRepository<Loan, Long> {
}
