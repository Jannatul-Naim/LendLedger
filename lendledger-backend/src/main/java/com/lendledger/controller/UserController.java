package com.lendledger.controller;

import com.lendledger.dto.common.MessageResponse;
import com.lendledger.dto.user.ChangePasswordRequest;
import com.lendledger.dto.user.UpdateProfileRequest;
import com.lendledger.dto.user.UserResponse;
import com.lendledger.security.UserPrincipal;
import com.lendledger.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * The logged-in user's own profile. "me" means "whoever owns the token",
 * so a user can never edit someone else's profile.
 */
@RestController
@RequestMapping("/api/users/me")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public UserResponse getMe(@AuthenticationPrincipal UserPrincipal principal) {
        return userService.getProfile(principal.getId());
    }

    @PutMapping
    public UserResponse updateMe(@AuthenticationPrincipal UserPrincipal principal,
                                 @Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateProfile(principal.getId(), request);
    }

    @PutMapping("/password")
    public MessageResponse changePassword(@AuthenticationPrincipal UserPrincipal principal,
                                          @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(principal.getId(), request);
        return new MessageResponse("Password changed successfully");
    }

    /** multipart/form-data with one file field called "photo". */
    @PostMapping(value = "/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UserResponse uploadPhoto(@AuthenticationPrincipal UserPrincipal principal,
                                    @RequestParam("photo") MultipartFile photo) {
        return userService.uploadProfilePhoto(principal.getId(), photo);
    }
}
