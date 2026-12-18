package com.example.lab2jee.repository;

import com.example.lab2jee.domain.Member;
import jakarta.data.repository.CrudRepository;
import jakarta.data.repository.Query;
import jakarta.data.repository.Repository;

import java.util.Optional;

@Repository
public interface Members extends CrudRepository<Member, Long> {
    // findByEmailIgnoreCase(...) is not supported by Hibernate's processor, so a small JDQL query instead
    @Query("where lower(email) = lower(:email)")
    Optional<Member> findByEmail(String email);
}
