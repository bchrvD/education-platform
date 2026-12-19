package ru.dbocharov.identity.mapper;

import org.springframework.stereotype.Component;
import ru.dbocharov.identity.dto.UserResponse;
import ru.dbocharov.identity.entity.User;

@Component
public class UserMapper implements Mapper <User, UserResponse>{
    @Override
    public UserResponse map(User user) {
        return new UserResponse(user.getId(),
                user.getEmail(), user.getDisplayName(),
                user.getRole(),
                user.isEnabled(),
                user.getCreatedAt());
    }
}
