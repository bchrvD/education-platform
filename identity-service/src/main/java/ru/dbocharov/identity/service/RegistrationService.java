package ru.dbocharov.identity.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dbocharov.identity.dto.RegisterRequest;
import ru.dbocharov.identity.dto.UserResponse;
import ru.dbocharov.identity.entity.Role;
import ru.dbocharov.identity.entity.User;
import ru.dbocharov.identity.exception.EmailAlreadyTakenException;
import ru.dbocharov.identity.exception.InvalidPasswordException;
import ru.dbocharov.identity.repository.UserRepository;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RegistrationService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    private final static int MAX_PASSWORD_BYTES = 72;

    @Transactional(readOnly = false)
    public UserResponse register(RegisterRequest request){
        String email = request.email().strip().toLowerCase(Locale.ROOT);
        if (userRepository.findByEmail(email).isPresent()) throw new EmailAlreadyTakenException("Данный email уже занят");
        int passwordBytesSize = request.password().getBytes(StandardCharsets.UTF_8).length;
        if (passwordBytesSize > MAX_PASSWORD_BYTES) throw new InvalidPasswordException("Пароль должен занимать не более 72 байт в UTF-8");
        User user = new User(email, passwordEncoder.encode(request.password()), Role.STUDENT, request.displayName().strip());
        User savedUser = userRepository.saveAndFlush(user);
        return new UserResponse(savedUser.getId(),
                savedUser.getEmail(),
                savedUser.getDisplayName(),
                savedUser.getRole(),
                savedUser.isEnabled(),
                savedUser.getCreatedAt()
        );
    }
}
