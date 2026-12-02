package com.lendledger.mapper;

import com.lendledger.dto.user.UserResponse;
import com.lendledger.entity.User;
import org.springframework.stereotype.Component;

/**
 * Converts User entities into UserResponse DTOs (so the password hash never leaves the server).
 */
@Component
public class UserMapper {

    public UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                user.getProfilePhotoUrl(),
                user.getCreatedAt()
        );
    }
}
