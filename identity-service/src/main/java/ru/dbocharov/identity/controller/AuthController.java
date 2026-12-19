package ru.dbocharov.identity.controller;

import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.dbocharov.identity.dto.*;
import ru.dbocharov.identity.service.LoginService;
import ru.dbocharov.identity.service.LogoutService;
import ru.dbocharov.identity.service.RefreshTokenService;
import ru.dbocharov.identity.service.RegistrationService;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final RegistrationService registrationService;
    private final LoginService loginService;
    private final RefreshTokenService refreshTokenService;
    private final LogoutService logoutService;

    @PostMapping("/register")
    @ApiResponse(responseCode = "201", description = "Пользователь создан")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest registerRequest){
        return ResponseEntity.status(HttpStatus.CREATED).body(registrationService.register(registerRequest));
    }

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest loginRequest){
        return ResponseEntity.ok(loginService.login(loginRequest));
    }

    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refresh(@Valid @RequestBody RefreshRequest refreshRequest){
        return ResponseEntity.ok(refreshTokenService.refresh(refreshRequest));
    }

    @PostMapping("/logout")
    @ApiResponse(responseCode = "204", description = "Операция выполнена")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshRequest refreshRequest){
        logoutService.logout(refreshRequest);
        return ResponseEntity.noContent().build();
    }
}
