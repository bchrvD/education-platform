package ru.dbocharov.identity.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dbocharov.identity.dto.LoginRequest;
import ru.dbocharov.identity.entity.User;
import ru.dbocharov.identity.exception.InvalidCredentialsException;
import ru.dbocharov.identity.repository.UserRepository;

import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthenticationService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public User authenticate(LoginRequest loginRequest){
        String email = loginRequest.email().strip().toLowerCase(Locale.ROOT);
        Optional<User> user = userRepository.findByEmail(email);
        if(user.isEmpty() || !user.get().isEnabled()) throw new InvalidCredentialsException();
        User presentUser = user.get();
        if (!passwordEncoder.matches(loginRequest.password(), presentUser.getPasswordHash())) throw new InvalidCredentialsException();
        return presentUser;
    }
}
