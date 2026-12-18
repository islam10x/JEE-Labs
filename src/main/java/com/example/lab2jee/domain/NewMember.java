package com.example.lab2jee.domain;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NewMember(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Email @Size(max = 200) String email
) {
}
