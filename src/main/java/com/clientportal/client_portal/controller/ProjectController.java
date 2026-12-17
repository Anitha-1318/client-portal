
package com.clientportal.client_portal.controller;

import com.clientportal.client_portal.entity.Project;
import com.clientportal.client_portal.entity.User;
import com.clientportal.client_portal.entity.Client;

import com.clientportal.client_portal.repository.UserRepository;
import com.clientportal.client_portal.repository.ClientRepository;

import com.clientportal.client_portal.service.ProjectService;
import com.clientportal.client_portal.service.ProjectActivityService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;

@Controller
public class ProjectController {

    private final ProjectService projectService;
    private final ProjectActivityService activityService;
    private final UserRepository userRepository;
    private final ClientRepository clientRepository;

    public ProjectController(
            ProjectService projectService,
            ProjectActivityService activityService,
            UserRepository userRepository,
            ClientRepository clientRepository) {

        this.projectService = projectService;
        this.activityService = activityService;
        this.userRepository = userRepository;
        this.clientRepository = clientRepository;
    }

    // Check whether the logged-in user is Admin
    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN"));
    }

    // Get the logged-in client's ID
    private Long getCurrentClientId(Authentication authentication) {

        User user = userRepository
                .findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        Client client = clientRepository
                .findByUserId(user.getId())
                .orElseThrow(() ->
                        new RuntimeException("Client profile not found"));

        return client.getId();
    }

    // Admin sees all projects; Client sees only their own projects
    @GetMapping("/projects")
    public String viewProjects(
            Model model,
            Authentication authentication) {

        boolean admin = isAdmin(authentication);

        if (admin) {
            model.addAttribute(
                    "projects",
                    projectService.getAllProjects());
        } else {
            Long clientId = getCurrentClientId(authentication);

            model.addAttribute(
                    "projects",
                    projectService.getProjectsByClientId(clientId));
        }

        model.addAttribute("isAdmin", admin);
        model.addAttribute("activePage", "projects");

        return "projects";
    }

    // Show New Project Form - Admin Only
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/projects/new")
    public String showProjectForm(Model model) {

        model.addAttribute("project", new Project());

        return "project-form";
    }

    // Save Project - Admin Only
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/projects/save")
    public String saveProject(@ModelAttribute Project project) {

        boolean isNew = project.getId() == null;

        Project savedProject = projectService.saveProject(project);

        if (isNew) {
            activityService.saveActivity(
                    savedProject.getId(),
                    null,
                    "Project Created",
                    "Project '" + savedProject.getName()
                            + "' was created.");
        } else {
            activityService.saveActivity(
                    savedProject.getId(),
                    null,
                    "Project Updated",
                    "Project '" + savedProject.getName()
                            + "' was updated.");
        }

        return "redirect:/projects";
    }

    // Edit Project - Admin Only
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/projects/edit/{id}")
    public String editProject(
            @PathVariable Long id,
            Model model) {

        Project project = projectService.getProjectById(id)
                .orElseThrow(() ->
                        new RuntimeException("Project not found"));

        model.addAttribute("project", project);

        return "project-form";
    }

    // Delete Project - Admin Only (POST)
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/projects/delete/{id}")
    public String deleteProject(@PathVariable Long id) {

        Project project = projectService.getProjectById(id)
                .orElseThrow(() ->
                        new RuntimeException("Project not found"));

        activityService.saveActivity(
                project.getId(),
                null,
                "Project Deleted",
                "Project '" + project.getName()
                        + "' was deleted.");

        projectService.deleteProject(id);

        return "redirect:/projects";
    }
}
