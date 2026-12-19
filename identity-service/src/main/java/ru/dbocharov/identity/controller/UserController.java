package ru.dbocharov.identity.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import ru.dbocharov.identity.dto.ChangePasswordRequest;
import ru.dbocharov.identity.exception.UserNotActiveException;
import ru.dbocharov.identity.service.UserService;

import java.util.Objects;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/user")
public class UserController {

    private final UserService userService;
    @PatchMapping("/password")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal Jwt jwt,  @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(UUID.fromString(Objects.requireNonNull(jwt.getSubject())), request);
        return ResponseEntity.noContent().build();
    }
}
