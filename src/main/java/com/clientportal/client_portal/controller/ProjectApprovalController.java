
package com.clientportal.client_portal.controller;

import com.clientportal.client_portal.entity.Client;
import com.clientportal.client_portal.entity.Project;
import com.clientportal.client_portal.entity.ProjectApproval;
import com.clientportal.client_portal.entity.User;

import com.clientportal.client_portal.repository.ClientRepository;
import com.clientportal.client_portal.repository.UserRepository;

import com.clientportal.client_portal.service.ProjectApprovalService;
import com.clientportal.client_portal.service.ProjectService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Objects;

@Controller
@PreAuthorize("hasAnyRole('ADMIN', 'CLIENT')")
public class ProjectApprovalController {

    private final ProjectApprovalService approvalService;
    private final ProjectService projectService;
    private final UserRepository userRepository;
    private final ClientRepository clientRepository;

    public ProjectApprovalController(
            ProjectApprovalService approvalService,
            ProjectService projectService,
            UserRepository userRepository,
            ClientRepository clientRepository) {

        this.approvalService = approvalService;
        this.projectService = projectService;
        this.userRepository = userRepository;
        this.clientRepository = clientRepository;
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN"));
    }

    private User getCurrentUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new RuntimeException("User not found."));
    }

    private Client getCurrentClient(Authentication authentication) {
        User user = getCurrentUser(authentication);

        return clientRepository.findByUserId(user.getId())
                .orElseThrow(() ->
                        new RuntimeException("Client profile not found."));
    }

    private Project getAuthorizedProject(
            Long projectId,
            Authentication authentication) {

        if (isAdmin(authentication)) {
            return projectService.getProjectById(projectId)
                    .orElseThrow(() ->
                            new RuntimeException("Project not found."));
        }

        Client client = getCurrentClient(authentication);

        return projectService
                .getProjectByIdAndClientId(projectId, client.getId())
                .orElseThrow(() ->
                        new RuntimeException("Project not found."));
    }

    @GetMapping("/projects/{projectId}/approval")
    public String viewApproval(
            @PathVariable Long projectId,
            Authentication authentication,
            Model model) {

        Project project = getAuthorizedProject(
                projectId, authentication);

        List<ProjectApproval> approvals =
                approvalService.getApprovalsByProjectId(projectId);

        ProjectApproval currentApproval = null;

        if (isAdmin(authentication)) {
            currentApproval = approvals.stream()
                    .filter(a -> Objects.equals(
                            a.getClientId(), project.getClientId()))
                    .findFirst()
                    .orElse(null);
        } else {
            Client client = getCurrentClient(authentication);

            currentApproval = approvals.stream()
                    .filter(a -> Objects.equals(
                            a.getClientId(), client.getId()))
                    .findFirst()
                    .orElse(null);
        }

        model.addAttribute("project", project);
        model.addAttribute("approvals", approvals);
        model.addAttribute("currentApproval", currentApproval);
        model.addAttribute("isAdmin", isAdmin(authentication));
        model.addAttribute("activePage", "projects");

        return "project-approval";
    }

    // ADMIN: Submit project for the first client review.
    @PostMapping("/projects/{projectId}/approval/submit")
    @PreAuthorize("hasRole('ADMIN')")
    public String submitForClientReview(
            @PathVariable Long projectId,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        Project project = getAuthorizedProject(
                projectId, authentication);

        if (project.getClientId() == null) {
            throw new IllegalStateException(
                    "Assign a client to this project before submitting it for review.");
        }

        approvalService.submitForClientReview(
                project.getId(),
                project.getClientId());

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Project submitted successfully for client review.");

        return "redirect:/projects/" + projectId + "/approval";
    }

    // ADMIN: Resubmit after completing requested changes.
    @PostMapping("/approvals/{approvalId}/resubmit")
    @PreAuthorize("hasRole('ADMIN')")
    public String resubmitForClientReview(
            @PathVariable Long approvalId,
            RedirectAttributes redirectAttributes) {

        ProjectApproval approval =
                approvalService.resubmitForClientReview(approvalId);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Project resubmitted successfully for client review.");

        return "redirect:/projects/"
                + approval.getProjectId() + "/approval";
    }

    // CLIENT: Approve their own project.
    @PostMapping("/approvals/{approvalId}/approve")
    @PreAuthorize("hasRole('CLIENT')")
    public String approveProject(
            @PathVariable Long approvalId,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        Client client = getCurrentClient(authentication);

        ProjectApproval approval = approvalService.approveProject(
                approvalId, client.getId());

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "You have successfully approved this project.");

        return "redirect:/projects/"
                + approval.getProjectId() + "/approval";
    }

    // CLIENT: Request changes with detailed feedback.
    @PostMapping("/approvals/{approvalId}/request-changes")
    @PreAuthorize("hasRole('CLIENT')")
    public String requestChanges(
            @PathVariable Long approvalId,
            @RequestParam String feedback,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        Client client = getCurrentClient(authentication);

        ProjectApproval approval = approvalService.requestChanges(
                approvalId,
                client.getId(),
                feedback);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Your change request has been sent to the Admin.");

        return "redirect:/projects/"
                + approval.getProjectId() + "/approval";
    }
}
