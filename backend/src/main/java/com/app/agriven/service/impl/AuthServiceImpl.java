package com.app.agriven.service.impl;

import com.app.agriven.dto.request.LoginRequest;
import com.app.agriven.dto.request.RegisterRequest;
import com.app.agriven.dto.response.JwtResponse;
import com.app.agriven.dto.response.UserResponse;
import com.app.agriven.entity.User;
import com.app.agriven.enums.UserRole;
import com.app.agriven.exception.BadRequestException;
import com.app.agriven.exception.CustomAuthException;
import com.app.agriven.repository.UserRepository;
import com.app.agriven.security.JwtUtil;
import com.app.agriven.service.AuthService;
import com.app.agriven.util.TextUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;

    @Override
    @Transactional
    public JwtResponse register(RegisterRequest request) {
        if (request.getRole() == UserRole.ADMIN) {
            throw new BadRequestException("Public registration is only allowed for CUSTOMER or FARMER roles");
        }

        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BadRequestException("An account with this email already exists");
        }

        User user = User.builder()
                .name(request.getName().trim())
                .email(normalizedEmail)
                .password(passwordEncoder.encode(request.getPassword()))
                .role(request.getRole())
                .phone(TextUtils.trimToNull(request.getPhone()))
                .address(TextUtils.trimToNull(request.getAddress()))
                .farmName(request.getRole() == UserRole.FARMER ? TextUtils.trimToNull(request.getFarmName()) : null)
                .active(true)
                .build();

        User saved = userRepository.save(user);
        String token = jwtUtil.generateToken(saved.getEmail(), saved.getRole().name());

        return JwtResponse.builder()
                .token(token)
                .user(UserResponse.from(saved))
                .build();
    }

    @Override
    public JwtResponse login(LoginRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.getPassword())
        );

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new CustomAuthException("Invalid email or password"));

        String token = jwtUtil.generateToken(user.getEmail(), user.getRole().name());
        return JwtResponse.builder()
                .token(token)
                .user(UserResponse.from(user))
                .build();
    }
}
