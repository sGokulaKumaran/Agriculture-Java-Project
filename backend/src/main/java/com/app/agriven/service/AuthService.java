package com.app.agriven.service;

import com.app.agriven.dto.request.LoginRequest;
import com.app.agriven.dto.request.RegisterRequest;
import com.app.agriven.dto.response.JwtResponse;

public interface AuthService {
    JwtResponse register(RegisterRequest request);
    JwtResponse login(LoginRequest request);
}
