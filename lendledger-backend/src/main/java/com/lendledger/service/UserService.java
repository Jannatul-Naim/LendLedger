package com.lendledger.service;

import com.lendledger.dto.user.ChangePasswordRequest;
import com.lendledger.dto.user.UpdateProfileRequest;
import com.lendledger.dto.user.UserResponse;
import org.springframework.web.multipart.MultipartFile;

/**
 * Profile management for the logged-in user.
 */
public interface UserService {

    UserResponse getProfile(Long userId);

    UserResponse updateProfile(Long userId, UpdateProfileRequest request);

    void changePassword(Long userId, ChangePasswordRequest request);

    UserResponse uploadProfilePhoto(Long userId, MultipartFile photo);
}
