
package com.clientportal.client_portal.controller;

import com.clientportal.client_portal.entity.Project;
import com.clientportal.client_portal.entity.Milestone;
import com.clientportal.client_portal.entity.ProjectActivity;
import com.clientportal.client_portal.entity.User;
import com.clientportal.client_portal.entity.Client;

import com.clientportal.client_portal.repository.UserRepository;
import com.clientportal.client_portal.repository.ClientRepository;

import com.clientportal.client_portal.service.ProjectService;
import com.clientportal.client_portal.service.MilestoneService;
import com.clientportal.client_portal.service.ProjectActivityService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.security.core.Authentication;

import java.util.List;

@Controller
public class HomeController {

    private final ProjectService projectService;
    private final MilestoneService milestoneService;
    private final ProjectActivityService activityService;
    private final UserRepository userRepository;
    private final ClientRepository clientRepository;

    public HomeController(
            ProjectService projectService,
            MilestoneService milestoneService,
            ProjectActivityService activityService,
            UserRepository userRepository,
            ClientRepository clientRepository) {

        this.projectService = projectService;
        this.milestoneService = milestoneService;
        this.activityService = activityService;
        this.userRepository = userRepository;
        this.clientRepository = clientRepository;
    }

    @GetMapping("/")
    public String home(
            Model model,
            Authentication authentication) {

        boolean isAdmin = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN"));

        List<Project> projects;
        List<Milestone> milestones;
        List<ProjectActivity> recentActivities;

        String profileName;
        String profileInitial;

        if (isAdmin) {

            // ADMIN: View all projects
            projects = projectService.getAllProjects();

            // ADMIN: View all milestones
            milestones = milestoneService.getAllMilestones();

            // ADMIN: View latest activities across all projects
            recentActivities = activityService.getRecentActivities();

            profileName = "Administrator";
            profileInitial = "A";

        } else {

            // Get logged-in client user
            User user = userRepository
                    .findByEmail(authentication.getName())
                    .orElseThrow(() ->
                            new RuntimeException("User not found"));

            // Get the client's profile
            Client client = clientRepository
                    .findByUserId(user.getId())
                    .orElseThrow(() ->
                            new RuntimeException("Client profile not found"));

            Long clientId = client.getId();

            // CLIENT: Fetch only their own projects
            projects = projectService.getProjectsByClientId(clientId);

            // CLIENT: Fetch only milestones from their projects
            milestones = milestoneService.getMilestonesByClientId(clientId);

            // CLIENT: Fetch only activities from their projects
            recentActivities =
                    activityService.getRecentActivitiesByClientId(clientId);

            // Use the actual logged-in user's name
            profileName = user.getName();

            if (profileName == null || profileName.isBlank()) {
                profileName = client.getContactPerson();
            }

            if (profileName == null || profileName.isBlank()) {
                profileName = client.getCompanyName();
            }

            if (profileName == null || profileName.isBlank()) {
                profileName = "Client";
            }

            profileInitial = profileName.substring(0, 1).toUpperCase();
        }

        // Calculate project statistics
        long activeProjects = projects.stream()
                .filter(project ->
                        "In Progress".equalsIgnoreCase(project.getStatus()))
                .count();

        long completedProjects = projects.stream()
                .filter(project ->
                        "Completed".equalsIgnoreCase(project.getStatus()))
                .count();

        // Send dashboard data
        model.addAttribute("projects", projects);
        model.addAttribute("milestones", milestones);
        model.addAttribute("recentActivities", recentActivities);

        model.addAttribute("activeProjects", activeProjects);
        model.addAttribute("totalProjects", projects.size());
        model.addAttribute("completedProjects", completedProjects);

        // Profile information
        model.addAttribute("isAdmin", isAdmin);
        model.addAttribute("profileName", profileName);
        model.addAttribute("profileInitial", profileInitial);

        model.addAttribute("activePage", "dashboard");

        return "home";
    }
}
