package ru.dbocharov.assessment.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import ru.dbocharov.assessment.security.SecurityErrorHandler;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter converter,
            SecurityErrorHandler securityErrorHandler
    ) {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/courses/{id}/assignments"
                        ).hasAnyRole("TEACHER", "STUDENT")
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/courses/{id}/assignments",
                                "/api/v1/assignments/{id}/publish"
                        ).hasRole("TEACHER")
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/assignments/{id}/submissions"
                        ).hasRole("STUDENT")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/assignments/{id}/submissions"
                        ).hasRole("TEACHER")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/assignments/{id}/me/submission"
                        ).hasRole("STUDENT")
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/v1/submissions/{id}/grade"
                        ).hasRole("TEACHER")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth -> oauth
                        .authenticationEntryPoint(securityErrorHandler)
                        .accessDeniedHandler(securityErrorHandler)
                        .jwt(jwt -> jwt
                                .jwtAuthenticationConverter(converter)))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(securityErrorHandler)
                        .accessDeniedHandler(securityErrorHandler))
                .build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities =
                new JwtGrantedAuthoritiesConverter();

        authorities.setAuthoritiesClaimName("role");
        authorities.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }
}
