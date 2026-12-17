
package com.clientportal.client_portal.controller;

import com.clientportal.client_portal.entity.Client;
import com.clientportal.client_portal.entity.Project;
import com.clientportal.client_portal.entity.ProjectComment;
import com.clientportal.client_portal.entity.User;

import com.clientportal.client_portal.repository.ClientRepository;
import com.clientportal.client_portal.repository.UserRepository;

import com.clientportal.client_portal.service.ProjectCommentService;
import com.clientportal.client_portal.service.ProjectService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/projects/{projectId}/comments")
@PreAuthorize("hasAnyRole('ADMIN', 'CLIENT')")
public class ProjectCommentController {

    private final ProjectCommentService commentService;
    private final ProjectService projectService;
    private final UserRepository userRepository;
    private final ClientRepository clientRepository;

    public ProjectCommentController(
            ProjectCommentService commentService,
            ProjectService projectService,
            UserRepository userRepository,
            ClientRepository clientRepository) {

        this.commentService = commentService;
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
                        new RuntimeException("User not found"));
    }

    private Project getAuthorizedProject(
            Long projectId,
            Authentication authentication) {

        if (isAdmin(authentication)) {
            return projectService.getProjectById(projectId)
                    .orElseThrow(() ->
                            new RuntimeException("Project not found"));
        }

        User user = getCurrentUser(authentication);

        Client client = clientRepository.findByUserId(user.getId())
                .orElseThrow(() ->
                        new RuntimeException("Client profile not found"));

        return projectService
                .getProjectByIdAndClientId(projectId, client.getId())
                .orElseThrow(() ->
                        new RuntimeException("Project not found"));
    }

    @GetMapping
    public String viewComments(
            @PathVariable Long projectId,
            Authentication authentication,
            Model model) {

        Project project = getAuthorizedProject(
                projectId, authentication);

        User currentUser = getCurrentUser(authentication);

        List<ProjectComment> comments =
                commentService.getCommentsByProjectId(projectId);

        Map<Long, String> commentAuthors = new HashMap<>();

        for (ProjectComment item : comments) {

            User author = userRepository.findById(item.getUserId())
                    .orElse(null);

            String authorRole = "User";

            if (author != null && author.getRole() != null) {
                String role = author.getRole().toUpperCase();

                if (role.contains("ADMIN")) {
                    authorRole = "Admin";
                } else if (role.contains("CLIENT")) {
                    authorRole = "Client";
                }
            }

            if (item.getUserId().equals(currentUser.getId())) {
                commentAuthors.put(
                        item.getUserId(),
                        "You (" + authorRole + ")"
                );
            } else {
                commentAuthors.put(
                        item.getUserId(),
                        authorRole
                );
            }
        }

        model.addAttribute("project", project);
        model.addAttribute("comments", comments);
        model.addAttribute("commentAuthors", commentAuthors);
        model.addAttribute("activePage", "projects");

        return "project-comments";
    }

    @PostMapping("/add")
    public String addComment(
            @PathVariable Long projectId,
            @RequestParam String comment,
            Authentication authentication) {

        Project project = getAuthorizedProject(
                projectId, authentication);

        User user = getCurrentUser(authentication);

        commentService.addComment(
                project.getId(),
                user.getId(),
                comment
        );

        return "redirect:/projects/" + projectId + "/comments";
    }
}
