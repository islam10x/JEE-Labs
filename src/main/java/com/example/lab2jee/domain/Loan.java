package com.example.lab2jee.domain;

import jakarta.json.bind.annotation.JsonbTransient;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
public class Loan {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    // kept as plain ids so the JSON looks the same as in Lab 2
    private Long bookId;
    private Long memberId;
    private Instant loanedAt;
    private Instant returnedAt;

    public Loan() { }

    public Loan(Long bookId, Long memberId, Instant loanedAt) {
        this.bookId = bookId;
        this.memberId = memberId;
        this.loanedAt = loanedAt;
    }

    @JsonbTransient
    public boolean isReturned() { return returnedAt != null; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getBookId() { return bookId; }
    public void setBookId(Long bookId) { this.bookId = bookId; }

    public Long getMemberId() { return memberId; }
    public void setMemberId(Long memberId) { this.memberId = memberId; }

    public Instant getLoanedAt() { return loanedAt; }
    public void setLoanedAt(Instant loanedAt) { this.loanedAt = loanedAt; }

    public Instant getReturnedAt() { return returnedAt; }
    public void setReturnedAt(Instant returnedAt) { this.returnedAt = returnedAt; }
}
