package com.app.agriven.service.impl;

import com.app.agriven.dto.request.UpdateProfileRequest;
import com.app.agriven.dto.response.UserResponse;
import com.app.agriven.entity.User;
import com.app.agriven.enums.UserRole;
import com.app.agriven.exception.ResourceNotFoundException;
import com.app.agriven.repository.UserRepository;
import com.app.agriven.service.UserService;
import com.app.agriven.util.TextUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;

    @Override
    public UserResponse getCurrentUserProfile(String email) {
        User user = findByEmail(email);
        return UserResponse.from(user);
    }

    @Override
    @Transactional
    public UserResponse updateCurrentUserProfile(String email, UpdateProfileRequest request) {
        User user = findByEmail(email);
        user.setName(request.getName().trim());
        user.setPhone(TextUtils.trimToNull(request.getPhone()));
        user.setAddress(TextUtils.trimToNull(request.getAddress()));
        if (user.getRole() == UserRole.FARMER) {
            user.setFarmName(TextUtils.trimToNull(request.getFarmName()));
        }
        return UserResponse.from(userRepository.save(user));
    }

    private User findByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
