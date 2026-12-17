
package com.clientportal.client_portal.service;

import com.clientportal.client_portal.entity.Task;
import com.clientportal.client_portal.repository.TaskRepository;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class TaskService {

    private final TaskRepository taskRepository;

    public TaskService(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    // Only Admin can create or update tasks
    @PreAuthorize("hasRole('ADMIN')")
    public Task saveTask(Task task) {
        return taskRepository.save(task);
    }

    // Only Admin can view all tasks
    @PreAuthorize("hasRole('ADMIN')")
    public List<Task> getAllTasks() {
        return taskRepository.findAll();
    }

    // Only Admin can access any task by ID
    @PreAuthorize("hasRole('ADMIN')")
    public Optional<Task> getTaskById(Long id) {
        return taskRepository.findById(id);
    }

    // Client can view tasks belonging to their own projects
    @PreAuthorize("hasAnyRole('ADMIN', 'CLIENT')")
    public List<Task> getTasksByClientId(Long clientId) {
        return taskRepository.findAllByClientId(clientId);
    }

    // Client can access an individual task only if it belongs to their project
    @PreAuthorize("hasAnyRole('ADMIN', 'CLIENT')")
    public Optional<Task> getTaskByIdForClient(
            Long taskId, Long clientId) {
        return taskRepository.findByIdAndClientId(taskId, clientId);
    }

    // Only Admin can delete tasks
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteTask(Long id) {
        taskRepository.deleteById(id);
    }
}
