package com.clientportal.client_portal.config;

import com.clientportal.client_portal.entity.User;
import com.clientportal.client_portal.entity.Client;
import com.clientportal.client_portal.repository.UserRepository;
import com.clientportal.client_portal.repository.ClientRepository;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.Optional;

@ControllerAdvice(annotations = Controller.class)
public class GlobalModelAttributes {

    private final UserRepository userRepository;
    private final ClientRepository clientRepository;

    public GlobalModelAttributes(
            UserRepository userRepository,
            ClientRepository clientRepository) {

        this.userRepository = userRepository;
        this.clientRepository = clientRepository;
    }

    @ModelAttribute
    public void addGlobalProfileAttributes(
            Model model,
            Authentication authentication) {

        if (authentication == null ||
                !authentication.isAuthenticated() ||
                "anonymousUser".equals(authentication.getPrincipal())) {
            return;
        }

        boolean isAdmin = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN"));

        model.addAttribute("isAdmin", isAdmin);

        if (isAdmin) {
            model.addAttribute("profileName", "Administrator");
            model.addAttribute("profileInitial", "A");
            return;
        }

        Optional<User> userOptional =
                userRepository.findByEmail(authentication.getName());

        if (userOptional.isEmpty()) {
            model.addAttribute("profileName", "Client");
            model.addAttribute("profileInitial", "C");
            return;
        }

        User user = userOptional.get();

        String profileName = user.getName();

        Optional<Client> clientOptional =
                clientRepository.findByUserId(user.getId());

        if (profileName == null || profileName.isBlank()) {
            if (clientOptional.isPresent()) {
                Client client = clientOptional.get();

                profileName = client.getContactPerson();

                if (profileName == null || profileName.isBlank()) {
                    profileName = client.getCompanyName();
                }
            }
        }

        if (profileName == null || profileName.isBlank()) {
            profileName = user.getEmail();
        }

        String profileInitial = profileName.substring(0, 1)
                .toUpperCase();

        model.addAttribute("profileName", profileName);
        model.addAttribute("profileInitial", profileInitial);
    }
}