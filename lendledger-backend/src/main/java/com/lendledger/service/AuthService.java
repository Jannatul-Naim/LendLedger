package com.lendledger.service;

import com.lendledger.dto.auth.AuthResponse;
import com.lendledger.dto.auth.LoginRequest;
import com.lendledger.dto.auth.RegisterRequest;

/**
 * Registration and login. (Controllers depend on this INTERFACE, not on the implementation.)
 */
public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);
}
