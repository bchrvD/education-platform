package ru.dbocharov.identity.controller;

import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.dbocharov.identity.dto.ChangePasswordRequest;
import ru.dbocharov.identity.service.UserService;

import java.util.Objects;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/user")
@SecurityRequirement(name = "bearerAuth") //Для сваггера
public class UserController {

    private final UserService userService;

    @PatchMapping("/password")
    @ApiResponse(responseCode = "204", description = "Операция выполнена")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal Jwt jwt,  @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(UUID.fromString(Objects.requireNonNull(jwt.getSubject())), request);
        return ResponseEntity.noContent().build();
    }
}
