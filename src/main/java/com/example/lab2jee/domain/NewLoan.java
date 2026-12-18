package com.example.lab2jee.domain;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record NewLoan(
        @NotNull @Positive Long bookId,
        @NotNull @Positive Long memberId
) {
}
