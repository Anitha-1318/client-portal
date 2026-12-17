
package com.clientportal.client_portal.service;

import com.clientportal.client_portal.entity.User;
import com.clientportal.client_portal.repository.UserRepository;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UsernameNotFoundException("User not found"));

        // Validate the role stored in the database
        if (user.getRole() == null || user.getRole().isBlank()) {
            throw new UsernameNotFoundException("User role is missing");
        }

        String role = user.getRole()
                .trim()
                .toUpperCase(Locale.ROOT);

        // Remove ROLE_ prefix if it is already present
        if (role.startsWith("ROLE_")) {
            role = role.substring(5);
        }

        // Only allow the two supported roles
        if (!role.equals("ADMIN") && !role.equals("CLIENT")) {
            throw new UsernameNotFoundException("Invalid user role");
        }

        if (user.getPassword() == null || user.getPassword().isBlank()) {
            throw new UsernameNotFoundException("User password is missing");
        }

        return org.springframework.security.core.userdetails.User
                .withUsername(user.getEmail())
                .password(user.getPassword())
                .roles(role)
                .build();
    }
}
