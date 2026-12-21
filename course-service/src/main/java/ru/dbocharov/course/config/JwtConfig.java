package ru.dbocharov.course.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import java.io.IOException;
import java.io.InputStream;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Configuration
@EnableConfigurationProperties(JwtProperties.class)
public class JwtConfig {

    @Bean
    public RSAPublicKey jwtPublicKey(JwtProperties properties) throws IOException {
        try (InputStream is = properties.publicKey().getInputStream()) {
            return RsaKeyConverters.x509().convert(is);
        }
    }

    @Bean
    public JwtDecoder jwtDecoder(
            RSAPublicKey publicKey,
            JwtProperties properties
    ) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(publicKey)
                .signatureAlgorithm(SignatureAlgorithm.RS256)
                .build();
        var timestamps = new JwtTimestampValidator(Duration.ZERO);
        var issuer = new JwtIssuerValidator(properties.issuer());

        var audience = new JwtClaimValidator<List<String>>(
                "aud",
                value -> value != null && value.contains(properties.audience())
        );
        var expirationRequired = new JwtClaimValidator<Instant>(
                "exp",
                Objects::nonNull
        );
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                timestamps,
                issuer,
                audience,
                expirationRequired
        ));
        return decoder;
    }

    @Bean
    public JwtDecoder internalJwtDecoder(RSAPublicKey publicKey, JwtProperties properties) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(publicKey)
                .signatureAlgorithm(SignatureAlgorithm.RS256)
                .build();
        var timestamps = new JwtTimestampValidator(Duration.ZERO);
        var issuer = new JwtIssuerValidator(properties.issuer());

        var audience = new JwtClaimValidator<List<String>>(
                "aud",
                value -> value != null && value.contains(properties.internalAudience())
        );
        var expirationRequired = new JwtClaimValidator<Instant>(
                "exp",
                Objects::nonNull
        );
        var tokenUse = new JwtClaimValidator<String>(
                "token_use",
                "service"::equals
        );
        var notEmptySub = new JwtClaimValidator<String>(
                "sub",
                value -> value !=null && !value.isBlank()
        );

        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                timestamps,
                issuer,
                audience,
                expirationRequired,
                tokenUse,
                notEmptySub
        ));
        return decoder;
    }
}
