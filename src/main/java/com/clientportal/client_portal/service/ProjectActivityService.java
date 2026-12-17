
package com.clientportal.client_portal.service;

import com.clientportal.client_portal.entity.ProjectActivity;
import com.clientportal.client_portal.repository.ProjectActivityRepository;

import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ProjectActivityService {

    private final ProjectActivityRepository activityRepository;

    public ProjectActivityService(
            ProjectActivityRepository activityRepository) {
        this.activityRepository = activityRepository;
    }

    // ADMIN ONLY: Create activity records
    @PreAuthorize("hasRole('ADMIN')")
    public ProjectActivity saveActivity(
            Long projectId,
            Long userId,
            String action,
            String description) {

        ProjectActivity activity = new ProjectActivity();

        activity.setProjectId(projectId);
        activity.setUserId(userId);
        activity.setAction(action);
        activity.setDescription(description);
        activity.setCreatedAt(LocalDateTime.now());

        return activityRepository.save(activity);
    }

    // ADMIN ONLY: Get latest 10 activities across all projects
    @PreAuthorize("hasRole('ADMIN')")
    public List<ProjectActivity> getRecentActivities() {
        return activityRepository.findTop10ByOrderByCreatedAtDesc();
    }

    // CLIENT ONLY: Get latest 10 activities from their own projects
    @PreAuthorize("hasRole('CLIENT')")
    public List<ProjectActivity> getRecentActivitiesByClientId(Long clientId) {
        return activityRepository.findByClientId(
                clientId,
                PageRequest.of(0, 10)
        );
    }
}
