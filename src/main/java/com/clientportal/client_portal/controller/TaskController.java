
package com.clientportal.client_portal.controller;

import com.clientportal.client_portal.entity.Client;
import com.clientportal.client_portal.entity.Project;
import com.clientportal.client_portal.entity.Task;
import com.clientportal.client_portal.entity.User;

import com.clientportal.client_portal.repository.ClientRepository;
import com.clientportal.client_portal.repository.ProjectRepository;
import com.clientportal.client_portal.repository.UserRepository;

import com.clientportal.client_portal.service.TaskService;
import com.clientportal.client_portal.service.ProjectActivityService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
public class TaskController {

    private final TaskService taskService;
    private final ProjectActivityService activityService;
    private final UserRepository userRepository;
    private final ClientRepository clientRepository;
    private final ProjectRepository projectRepository;

    public TaskController(
            TaskService taskService,
            ProjectActivityService activityService,
            UserRepository userRepository,
            ClientRepository clientRepository,
            ProjectRepository projectRepository) {

        this.taskService = taskService;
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
                .orElseThrow(() -> new RuntimeException("User not found"));

        Client client = clientRepository.findByUserId(user.getId())
                .orElseThrow(() ->
                        new RuntimeException("Client profile not found"));

        return client.getId();
    }

    private boolean isAdminRole(String role) {
        return role != null &&
                role.replace("ROLE_", "").equalsIgnoreCase("ADMIN");
    }

    // Load project and Admin-user dropdown options
    private void loadTaskFormOptions(Model model) {

        model.addAttribute("projects", projectRepository.findAll());

        List<User> adminUsers = userRepository.findAll()
                .stream()
                .filter(user -> isAdminRole(user.getRole()))
                .toList();

        model.addAttribute("adminUsers", adminUsers);
    }

    // Build name maps only for tasks visible to the current login
    private void loadTaskDisplayNames(Model model, List<Task> tasks) {

        Set<Long> projectIds = tasks.stream()
                .map(task -> task.getProjectId())
                .filter(id -> id != null)
                .collect(Collectors.toSet());

        Set<Long> userIds = tasks.stream()
                .map(task -> task.getAssignedTo())
                .filter(id -> id != null)
                .collect(Collectors.toSet());

        Map<Long, String> projectNames = new HashMap<>();
        Map<Long, String> assignedUserNames = new HashMap<>();

        for (Project project : projectRepository.findAllById(projectIds)) {
            projectNames.put(project.getId(), project.getName());
        }

        for (User user : userRepository.findAllById(userIds)) {
            assignedUserNames.put(user.getId(), user.getName());
        }

        model.addAttribute("projectNames", projectNames);
        model.addAttribute("assignedUserNames", assignedUserNames);
    }

    // Admin sees all tasks; Client sees only their own project tasks
    @GetMapping("/tasks")
    public String viewTasks(
            Model model,
            Authentication authentication) {

        boolean admin = isAdmin(authentication);

        List<Task> tasks;

        if (admin) {
            tasks = taskService.getAllTasks();
        } else {
            Long clientId = getCurrentClientId(authentication);
            tasks = taskService.getTasksByClientId(clientId);
        }

        model.addAttribute("tasks", tasks);
        model.addAttribute("isAdmin", admin);
        model.addAttribute("activePage", "tasks");

        loadTaskDisplayNames(model, tasks);

        return "tasks";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/tasks/new")
    public String showTaskForm(Model model) {

        model.addAttribute("task", new Task());
        loadTaskFormOptions(model);

        return "task-form";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/tasks/save")
    public String saveTask(@ModelAttribute Task task) {

        if (task.getProjectId() == null ||
                !projectRepository.existsById(task.getProjectId())) {
            throw new IllegalArgumentException("Please select a valid project.");
        }

        if (task.getAssignedTo() != null) {

            User assignedUser = userRepository.findById(task.getAssignedTo())
                    .orElseThrow(() ->
                            new IllegalArgumentException("Assigned user not found."));

            if (!isAdminRole(assignedUser.getRole())) {
                throw new IllegalArgumentException(
                        "Tasks can only be assigned to Admin users.");
            }
        }

        boolean isNew = task.getId() == null;

        Task savedTask = taskService.saveTask(task);

        if (isNew) {
            activityService.saveActivity(
                    savedTask.getProjectId(),
                    null,
                    "Task Created",
                    "Task '" + savedTask.getTitle() + "' was created."
            );
        } else {
            activityService.saveActivity(
                    savedTask.getProjectId(),
                    null,
                    "Task Updated",
                    "Task '" + savedTask.getTitle() + "' was updated."
            );
        }

        return "redirect:/tasks";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/tasks/edit/{id}")
    public String editTask(
            @PathVariable Long id,
            Model model) {

        Task task = taskService.getTaskById(id)
                .orElseThrow(() -> new RuntimeException("Task not found"));

        model.addAttribute("task", task);
        loadTaskFormOptions(model);

        return "task-form";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/tasks/delete/{id}")
    public String deleteTask(@PathVariable Long id) {

        Task task = taskService.getTaskById(id)
                .orElseThrow(() -> new RuntimeException("Task not found"));

        activityService.saveActivity(
                task.getProjectId(),
                null,
                "Task Deleted",
                "Task '" + task.getTitle() + "' was deleted."
        );

        taskService.deleteTask(id);

        return "redirect:/tasks";
    }
}
