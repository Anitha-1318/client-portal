
package com.clientportal.client_portal.controller;

import com.clientportal.client_portal.entity.Client;
import com.clientportal.client_portal.entity.ProjectActivity;
import com.clientportal.client_portal.entity.User;

import com.clientportal.client_portal.repository.ClientRepository;
import com.clientportal.client_portal.repository.UserRepository;

import com.clientportal.client_portal.service.ProjectActivityService;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class ProjectActivityController {

    private final ProjectActivityService projectActivityService;
    private final UserRepository userRepository;
    private final ClientRepository clientRepository;

    public ProjectActivityController(
            ProjectActivityService projectActivityService,
            UserRepository userRepository,
            ClientRepository clientRepository) {

        this.projectActivityService = projectActivityService;
        this.userRepository = userRepository;
        this.clientRepository = clientRepository;
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN"));
    }

    private Long getCurrentClientId(Authentication authentication) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        Client client = clientRepository.findByUserId(user.getId())
                .orElseThrow(() ->
                        new RuntimeException("Client profile not found"));

        return client.getId();
    }

    // ADMIN AND CLIENT: View permitted activities
    @GetMapping("/activity")
    public String viewActivity(
            Model model,
            Authentication authentication) {

        boolean admin = isAdmin(authentication);

        List<ProjectActivity> activities;

        if (admin) {
            activities = projectActivityService.getRecentActivities();
        } else {
            Long clientId = getCurrentClientId(authentication);

            activities = projectActivityService
                    .getRecentActivitiesByClientId(clientId);
        }

        model.addAttribute("activities", activities);
        model.addAttribute("isAdmin", admin);
        model.addAttribute("activePage", "activity");

        return "activity";
    }
}
