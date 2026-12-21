package ru.dbocharov.identity.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import ru.dbocharov.identity.config.JwtProperties;
import ru.dbocharov.identity.dto.ServiceAuthRequest;
import ru.dbocharov.identity.dto.ServiceAuthResponse;
import ru.dbocharov.identity.exception.InvalidServiceCredentials;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ServiceTokenProvider {
    private final ServiceAuthProperties serviceAuthProperties;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final JwtProperties jwtProperties;

    public ServiceAuthResponse auth(ServiceAuthRequest request){
        String clientId = request.clientId();
        var client = serviceAuthProperties.clients().get(clientId);
        if (client == null) throw new InvalidServiceCredentials("Неверные credentials сервиса");
        if (!passwordEncoder.matches(request.clientSecret(), client.secretHash())) throw new InvalidServiceCredentials("Неверные credentials сервиса");
        Instant now = Instant.now();
        Duration ttl = serviceAuthProperties.tokenTtl();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(jwtProperties.issuer())
                .subject(clientId)
                .audience(List.of(client.audience()))
                .issuedAt(now)
                .expiresAt(now.plus(ttl))
                .claim("scope", client.scope())
                .claim("token_use", "service")
                .build();
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).build();
        var parameters = JwtEncoderParameters.from(header, claims);
        String token = jwtEncoder.encode(parameters).getTokenValue();
        return new ServiceAuthResponse(
                token,
                ttl.getSeconds()
        );
    }
}
