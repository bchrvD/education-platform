package ru.dbocharov.identity.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dbocharov.identity.dto.RefreshRequest;

import ru.dbocharov.identity.repository.RefreshSessionRepository;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class LogoutService {
    private final RefreshSessionRepository refreshSessionRepository;
    private final RefreshTokenGenerator refreshTokenGenerator;
    @Transactional
    public void logout(RefreshRequest request){
        String refreshToken = request.refreshToken();
        String hash = refreshTokenGenerator.hash(refreshToken);
        refreshSessionRepository.findByTokenHash(hash).ifPresent(session ->
                session.revoke(Instant.now()));
    }
}
