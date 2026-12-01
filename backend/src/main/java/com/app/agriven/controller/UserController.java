package com.app.agriven.controller;

import com.app.agriven.dto.request.UpdateProfileRequest;
import com.app.agriven.dto.response.ApiResponse;
import com.app.agriven.dto.response.UserResponse;
import com.app.agriven.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> getMyProfile(Authentication authentication) {
        UserResponse profile = userService.getCurrentUserProfile(authentication.getName());
        return ResponseEntity.ok(ApiResponse.ok("Profile fetched", profile));
    }

    @PutMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> updateMyProfile(
            Authentication authentication,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        UserResponse updated = userService.updateCurrentUserProfile(authentication.getName(), request);
        return ResponseEntity.ok(ApiResponse.ok("Profile updated", updated));
    }
}
