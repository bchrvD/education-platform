package ru.dbocharov.identity.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dbocharov.identity.config.JwtProperties;
import ru.dbocharov.identity.dto.LoginRequest;
import ru.dbocharov.identity.dto.TokenResponse;
import ru.dbocharov.identity.entity.RefreshSession;
import ru.dbocharov.identity.entity.User;
import ru.dbocharov.identity.repository.RefreshSessionRepository;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class LoginService {
    private final AuthenticationService authenticationService;
    private final AccessTokenService accessTokenService;
    private final RefreshTokenGenerator refreshTokenGenerator;
    private final RefreshSessionRepository refreshSessionRepository;
    private final JwtProperties jwtProperties;

    @Transactional
    public TokenResponse login(LoginRequest request){
        User user = authenticationService.authenticate(request);
        String rawToken = refreshTokenGenerator.generate();
        String hashToken = refreshTokenGenerator.hash(rawToken);
        RefreshSession session = new RefreshSession(user, hashToken, Instant.now().plus(jwtProperties.refreshTokenTtl()));
        refreshSessionRepository.save(session);
        String access = accessTokenService.generate(user);
        return new TokenResponse(access, rawToken);
    }
}
