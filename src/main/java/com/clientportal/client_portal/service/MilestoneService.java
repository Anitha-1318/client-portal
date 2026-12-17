
package com.clientportal.client_portal.service;

import com.clientportal.client_portal.entity.Milestone;
import com.clientportal.client_portal.repository.MilestoneRepository;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class MilestoneService {

    private final MilestoneRepository milestoneRepository;

    public MilestoneService(MilestoneRepository milestoneRepository) {
        this.milestoneRepository = milestoneRepository;
    }

    // Only Admin can create or update milestones
    @PreAuthorize("hasRole('ADMIN')")
    public Milestone saveMilestone(Milestone milestone) {
        return milestoneRepository.save(milestone);
    }

    // Only Admin can view all milestones
    @PreAuthorize("hasRole('ADMIN')")
    public List<Milestone> getAllMilestones() {
        return milestoneRepository.findAll();
    }

    // Only Admin can fetch any milestone by ID
    @PreAuthorize("hasRole('ADMIN')")
    public Optional<Milestone> getMilestoneById(Long id) {
        return milestoneRepository.findById(id);
    }

    // Client can view milestones belonging to their own projects
    @PreAuthorize("hasAnyRole('ADMIN', 'CLIENT')")
    public List<Milestone> getMilestonesByClientId(Long clientId) {
        return milestoneRepository.findAllByClientId(clientId);
    }

    // Client can fetch a milestone only if it belongs to their project
    @PreAuthorize("hasAnyRole('ADMIN', 'CLIENT')")
    public Optional<Milestone> getMilestoneByIdForClient(
            Long milestoneId, Long clientId) {
        return milestoneRepository.findByIdAndClientId(milestoneId, clientId);
    }

    // Only Admin can delete milestones
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteMilestone(Long id) {
        milestoneRepository.deleteById(id);
    }
}
