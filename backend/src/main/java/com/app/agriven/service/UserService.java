package com.app.agriven.service;

import com.app.agriven.dto.request.UpdateProfileRequest;
import com.app.agriven.dto.response.UserResponse;

public interface UserService {
    UserResponse getCurrentUserProfile(String email);
    UserResponse updateCurrentUserProfile(String email, UpdateProfileRequest request);
}
