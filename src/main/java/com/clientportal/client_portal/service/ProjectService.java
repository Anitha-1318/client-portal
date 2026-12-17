
package com.clientportal.client_portal.service;

import com.clientportal.client_portal.entity.Project;
import com.clientportal.client_portal.repository.ProjectRepository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final JdbcTemplate jdbcTemplate;

    public ProjectService(
            ProjectRepository projectRepository,
            JdbcTemplate jdbcTemplate) {
        this.projectRepository = projectRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    // Only Admin can create or update projects
    @PreAuthorize("hasRole('ADMIN')")
    public Project saveProject(Project project) {
        return projectRepository.save(project);
    }

    // Only Admin can retrieve all projects
    @PreAuthorize("hasRole('ADMIN')")
    public List<Project> getAllProjects() {
        return projectRepository.findAll();
    }

    // Admin and Clients can retrieve projects by client ID
    @PreAuthorize("hasAnyRole('ADMIN', 'CLIENT')")
    public List<Project> getProjectsByClientId(Long clientId) {
        return projectRepository.findByClientId(clientId);
    }

    // Only Admin can retrieve a project by unrestricted ID
    @PreAuthorize("hasRole('ADMIN')")
    public Optional<Project> getProjectById(Long id) {
        return projectRepository.findById(id);
    }

    // Admin and Clients can retrieve a project belonging to a specific client
    @PreAuthorize("hasAnyRole('ADMIN', 'CLIENT')")
    public Optional<Project> getProjectByIdAndClientId(
            Long id, Long clientId) {
        return projectRepository.findByIdAndClientId(id, clientId);
    }

    // Only Admin can delete projects and their dependent records
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void deleteProject(Long id) {

        if (!projectRepository.existsById(id)) {
            throw new IllegalArgumentException("Project not found: " + id);
        }

        // Delete invoice items belonging to this project's invoices
        jdbcTemplate.update(
            "DELETE FROM invoice_items WHERE invoice_id IN " +
            "(SELECT id FROM invoices WHERE project_id = ?)",
            id
        );

        // Delete records that reference the project
        jdbcTemplate.update(
            "DELETE FROM project_activities WHERE project_id = ?", id
        );

        jdbcTemplate.update(
            "DELETE FROM project_comments WHERE project_id = ?", id
        );

        jdbcTemplate.update(
            "DELETE FROM project_approvals WHERE project_id = ?", id
        );

        jdbcTemplate.update(
            "DELETE FROM tasks WHERE project_id = ?", id
        );

        jdbcTemplate.update(
            "DELETE FROM milestones WHERE project_id = ?", id
        );

        jdbcTemplate.update(
            "DELETE FROM documents WHERE project_id = ?", id
        );

        jdbcTemplate.update(
            "DELETE FROM invoices WHERE project_id = ?", id
        );

        // Finally, delete the project
        projectRepository.deleteById(id);
    }
}
