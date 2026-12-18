package com.mathan.nimbusvault.service;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import com.mathan.nimbusvault.dto.response.UserLookupResponse;
import com.mathan.nimbusvault.entity.User;
import com.mathan.nimbusvault.exception.ResourceNotFoundException;
import com.mathan.nimbusvault.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    public User getCurrentUser() {

        UserDetails userDetails = (UserDetails)
                SecurityContextHolder.getContext()
                        .getAuthentication()
                        .getPrincipal();

        String email = userDetails.getUsername();

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Authenticated user not found"
                        ));
    }

    public UserLookupResponse findUserByEmail(String email) {

        User user = userRepository.findByEmail(email.trim())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with email: " + email
                ));

        return new UserLookupResponse(
                user.getId(),
                user.getName(),
                user.getEmail()
        );
    }
}