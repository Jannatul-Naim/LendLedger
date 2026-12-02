package com.lendledger.service.impl;

import com.lendledger.dto.auth.AuthResponse;
import com.lendledger.dto.auth.LoginRequest;
import com.lendledger.dto.auth.RegisterRequest;
import com.lendledger.entity.User;
import com.lendledger.enums.Role;
import com.lendledger.exception.DuplicateResourceException;
import com.lendledger.exception.ResourceNotFoundException;
import com.lendledger.mapper.UserMapper;
import com.lendledger.repository.UserRepository;
import com.lendledger.security.JwtService;
import com.lendledger.security.UserPrincipal;
import com.lendledger.service.AuthService;
import com.lendledger.service.ContactService;
import com.lendledger.util.TextUtils;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registration: check duplicates -> hash password (BCrypt) -> save -> return a JWT.
 * Login: let Spring Security's AuthenticationManager check the password -> return a JWT.
 */
@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserMapper userMapper;
    private final ContactService contactService;

    public AuthServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder,
                           AuthenticationManager authenticationManager, JwtService jwtService,
                           UserMapper userMapper, ContactService contactService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userMapper = userMapper;
        this.contactService = contactService;
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = TextUtils.normalizeEmail(request.email());
        String phone = TextUtils.trimToNull(request.phone());

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Email is already registered");
        }
        if (phone != null && userRepository.existsByPhone(phone)) {
            throw new DuplicateResourceException("Phone number is already registered");
        }

        User user = new User(request.fullName().trim(), email, phone,
                passwordEncoder.encode(request.password()), Role.USER);
        user = userRepository.save(user);

        // People who already saved this person as a contact are now linked to the account.
        contactService.linkExistingContactsTo(user);

        return buildAuthResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        // Throws BadCredentialsException (-> 401) if email or password is wrong.
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(TextUtils.normalizeEmail(request.email()),
                        request.password()));

        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User", principal.getId()));
        return buildAuthResponse(user);
    }

    private AuthResponse buildAuthResponse(User user) {
        String token = jwtService.generateToken(UserPrincipal.from(user));
        return AuthResponse.bearer(token, jwtService.getExpirationMs(), userMapper.toResponse(user));
    }
}
