package com.lendledger.service.impl;

import com.lendledger.dto.user.ChangePasswordRequest;
import com.lendledger.dto.user.UpdateProfileRequest;
import com.lendledger.dto.user.UserResponse;
import com.lendledger.entity.User;
import com.lendledger.exception.BusinessRuleException;
import com.lendledger.exception.DuplicateResourceException;
import com.lendledger.exception.ResourceNotFoundException;
import com.lendledger.mapper.UserMapper;
import com.lendledger.repository.UserRepository;
import com.lendledger.service.FileStorageService;
import com.lendledger.service.UserService;
import com.lendledger.util.TextUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Profile management. Changes are saved automatically at the end of each
 * {@code @Transactional} method (JPA "dirty checking" notices the changed fields).
 */
@Service
public class UserServiceImpl implements UserService {

    private static final String PROFILE_FOLDER = "profiles";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final FileStorageService fileStorageService;
    private final UserMapper userMapper;

    public UserServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder,
                           FileStorageService fileStorageService, UserMapper userMapper) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.fileStorageService = fileStorageService;
        this.userMapper = userMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getProfile(Long userId) {
        return userMapper.toResponse(findUser(userId));
    }

    @Override
    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = findUser(userId);
        String phone = TextUtils.trimToNull(request.phone());

        if (phone != null && userRepository.phoneUsedByOtherUser(phone, userId)) {
            throw new DuplicateResourceException("Phone number is already used by another account");
        }

        user.updateProfile(request.fullName().trim(), phone);
        return userMapper.toResponse(user);
    }

    @Override
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = findUser(userId);

        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new BusinessRuleException("Current password is incorrect");
        }
        if (!request.newPassword().equals(request.confirmNewPassword())) {
            throw new BusinessRuleException("New password and confirmation do not match");
        }
        if (request.newPassword().equals(request.currentPassword())) {
            throw new BusinessRuleException("New password must be different from the current password");
        }

        user.changePassword(passwordEncoder.encode(request.newPassword()));
    }

    @Override
    @Transactional
    public UserResponse uploadProfilePhoto(Long userId, MultipartFile photo) {
        User user = findUser(userId);
        String oldPhoto = user.getProfilePhotoUrl();

        String newPhoto = fileStorageService.storeImage(photo, PROFILE_FOLDER);
        user.changeProfilePhoto(newPhoto);
        fileStorageService.delete(oldPhoto);   // clean up the previous picture

        return userMapper.toResponse(user);
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
    }
}
