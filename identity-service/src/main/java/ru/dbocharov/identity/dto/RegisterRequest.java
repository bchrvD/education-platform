package ru.dbocharov.identity.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(@NotBlank(message = "email should be not blank")
                              @Email(message = "incorrect email format")
                              @Size(max = 255, message = "email should be shorter than 255 symbols")
                              String email,
                              @NotBlank(message = "password should be not blank")
                              @Size(min = 8, message = "password should be longer than 8 sumbols")
                              String password,
                              @NotBlank(message = "name should be not blank")
                              @Size(max = 100, message = "name should be shorter than 100 symbols" )
                              String displayName) {
}
