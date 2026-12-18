package ru.dbocharov.identity.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.dbocharov.identity.config.JwtProperties;
import ru.dbocharov.identity.dto.RefreshRequest;
import ru.dbocharov.identity.dto.TokenResponse;
import ru.dbocharov.identity.entity.RefreshSession;
import ru.dbocharov.identity.entity.User;
import ru.dbocharov.identity.exception.InvalidRefreshTokenException;
import ru.dbocharov.identity.repository.RefreshSessionRepository;

import java.time.Instant;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {
    private final RefreshSessionRepository refreshSessionRepository;
    private final RefreshTokenGenerator refreshTokenGenerator;
    private final AccessTokenService accessTokenService;
    private final JwtProperties jwtProperties;

    @Transactional
    public TokenResponse refresh(RefreshRequest request) {
        String tokenHash = refreshTokenGenerator.hash(request.refreshToken());
        Optional<RefreshSession> session = refreshSessionRepository.findByTokenHash(tokenHash);
        if (session.isEmpty()) throw new InvalidRefreshTokenException();
        RefreshSession presentSession = session.get();
        Instant now = Instant.now();
        User currentUser = presentSession.getUser();
        if (!(presentSession.isActiveAt(now) && currentUser.isEnabled()))
            throw new InvalidRefreshTokenException();
        presentSession.revoke(now);
        String newRefresh = refreshTokenGenerator.generate();
        String hashNewRefresh = refreshTokenGenerator.hash(newRefresh);
        RefreshSession newSession = new RefreshSession(
                currentUser,
                hashNewRefresh,
                now.plus(jwtProperties.refreshTokenTtl())
        );
        refreshSessionRepository.save(newSession);
        String access = accessTokenService.generate(currentUser);
        return new TokenResponse(
                access,
                newRefresh
        );
    }
}
