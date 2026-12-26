
package com.tripmateai.modules.user.service;

import com.tripmateai.common.exception.ResourceNotFoundException;
import com.tripmateai.modules.user.dto.UserResponse;
import com.tripmateai.modules.user.entity.User;
import com.tripmateai.modules.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // Create a new user
    public User createUser(User user) {

        if (userRepository.existsByEmail(user.getEmail())) {
            throw new IllegalArgumentException(
                    "Email is already registered"
            );
        }

        return userRepository.save(user);
    }

    // Get user by ID
    @Transactional(readOnly = true)
    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found with ID: " + id
                        )
                );
    }

    // Get all users
    @Transactional(readOnly = true)
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    // Get user by email
    @Transactional(readOnly = true)
    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found with email: " + email
                        )
                );
    }
    @Transactional(readOnly = true)
public UserResponse getUserResponseById(Long id) {
    User user = getUserById(id);
    return toUserResponse(user);
}

@Transactional(readOnly = true)
public List<UserResponse> getAllUserResponses() {
    return userRepository.findAll()
            .stream()
            .map(this::toUserResponse)
            .toList();
}

private UserResponse toUserResponse(User user) {
    return new UserResponse(
            user.getId(),
            user.getFirstName(),
            user.getLastName(),
            user.getEmail(),
            user.getCreatedAt(),
            user.getUpdatedAt()
    );
}
}
