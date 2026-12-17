
package com.clientportal.client_portal.controller;

import com.clientportal.client_portal.entity.Client;
import com.clientportal.client_portal.entity.Milestone;
import com.clientportal.client_portal.entity.Project;
import com.clientportal.client_portal.entity.User;

import com.clientportal.client_portal.repository.ClientRepository;
import com.clientportal.client_portal.repository.ProjectRepository;
import com.clientportal.client_portal.repository.UserRepository;

import com.clientportal.client_portal.service.MilestoneService;
import com.clientportal.client_portal.service.ProjectActivityService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
public class MilestoneController {

    private final MilestoneService milestoneService;
    private final ProjectActivityService activityService;
    private final UserRepository userRepository;
    private final ClientRepository clientRepository;
    private final ProjectRepository projectRepository;

    public MilestoneController(
            MilestoneService milestoneService,
            ProjectActivityService activityService,
            UserRepository userRepository,
            ClientRepository clientRepository,
            ProjectRepository projectRepository) {

        this.milestoneService = milestoneService;
        this.activityService = activityService;
        this.userRepository = userRepository;
        this.clientRepository = clientRepository;
        this.projectRepository = projectRepository;
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities()
                .stream()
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

    private void addProjectsToModel(Model model) {
        List<Project> projects = projectRepository.findAll();
        model.addAttribute("projects", projects);
    }

    @GetMapping("/milestones")
    public String viewMilestones(
            Model model,
            Authentication authentication) {

        boolean admin = isAdmin(authentication);

        if (admin) {
            model.addAttribute(
                    "milestones",
                    milestoneService.getAllMilestones());
        } else {
            Long clientId = getCurrentClientId(authentication);

            model.addAttribute(
                    "milestones",
                    milestoneService.getMilestonesByClientId(clientId));
        }

        model.addAttribute("isAdmin", admin);
        model.addAttribute("activePage", "milestones");

        return "milestones";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/milestones/new")
    public String showMilestoneForm(Model model) {

        model.addAttribute("milestone", new Milestone());
        addProjectsToModel(model);

        return "milestone-form";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/milestones/save")
    public String saveMilestone(
            @ModelAttribute Milestone milestone,
            Model model) {

        boolean isNew = milestone.getId() == null;

        // Validate that a project has been selected.
        if (milestone.getProjectId() == null ||
                !projectRepository.existsById(milestone.getProjectId())) {

            model.addAttribute(
                    "errorMessage",
                    "Please select a valid existing project.");

            addProjectsToModel(model);

            return "milestone-form";
        }

        Milestone savedMilestone =
                milestoneService.saveMilestone(milestone);

        if (isNew) {
            activityService.saveActivity(
                    savedMilestone.getProjectId(),
                    null,
                    "Milestone Created",
                    "Milestone '" + savedMilestone.getName()
                            + "' was created."
            );
        } else {
            activityService.saveActivity(
                    savedMilestone.getProjectId(),
                    null,
                    "Milestone Updated",
                    "Milestone '" + savedMilestone.getName()
                            + "' was updated."
            );
        }

        return "redirect:/milestones";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/milestones/edit/{id}")
    public String editMilestone(
            @PathVariable Long id,
            Model model) {

        Milestone milestone =
                milestoneService.getMilestoneById(id)
                        .orElseThrow(() ->
                                new RuntimeException("Milestone not found"));

        model.addAttribute("milestone", milestone);
        addProjectsToModel(model);

        return "milestone-form";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/milestones/delete/{id}")
    public String deleteMilestone(@PathVariable Long id) {

        Milestone milestone =
                milestoneService.getMilestoneById(id)
                        .orElseThrow(() ->
                                new RuntimeException("Milestone not found"));

        activityService.saveActivity(
                milestone.getProjectId(),
                null,
                "Milestone Deleted",
                "Milestone '" + milestone.getName()
                        + "' was deleted."
        );

        milestoneService.deleteMilestone(id);

        return "redirect:/milestones";
    }
}
