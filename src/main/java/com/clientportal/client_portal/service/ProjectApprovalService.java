
package com.clientportal.client_portal.service;

import com.clientportal.client_portal.entity.ProjectApproval;
import com.clientportal.client_portal.repository.ProjectApprovalRepository;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProjectApprovalService {

    private final ProjectApprovalRepository approvalRepository;

    public ProjectApprovalService(
            ProjectApprovalRepository approvalRepository) {
        this.approvalRepository = approvalRepository;
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'CLIENT')")
    public List<ProjectApproval> getApprovalsByProjectId(Long projectId) {
        return approvalRepository
                .findByProjectIdOrderByCreatedAtDesc(projectId);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'CLIENT')")
    public List<ProjectApproval> getApprovalsByClientId(Long clientId) {
        return approvalRepository
                .findByClientIdOrderByCreatedAtDesc(clientId);
    }

    // ADMIN submits a project for the first client review.
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ProjectApproval submitForClientReview(
            Long projectId, Long clientId) {

        ProjectApproval approval = approvalRepository
                .findByProjectIdAndClientId(projectId, clientId)
                .orElse(null);

        if (approval != null) {
            throw new IllegalStateException(
                    "An approval record already exists. Use resubmit after changes are requested.");
        }

        approval = new ProjectApproval();
        approval.setProjectId(projectId);
        approval.setClientId(clientId);
        approval.setFeedback(null);
        approval.setApprovalStatus("SUBMITTED_FOR_REVIEW");

        return approvalRepository.save(approval);
    }

    // CLIENT approves their own project.
    @PreAuthorize("hasRole('CLIENT')")
    @Transactional
    public ProjectApproval approveProject(
            Long approvalId, Long clientId) {

        ProjectApproval approval = getClientApproval(
                approvalId, clientId);

        validateWaitingForClient(approval);

        approval.setApprovalStatus("APPROVED");

        return approvalRepository.save(approval);
    }

    // CLIENT requests changes and must provide detailed feedback.
    @PreAuthorize("hasRole('CLIENT')")
    @Transactional
    public ProjectApproval requestChanges(
            Long approvalId,
            Long clientId,
            String feedback) {

        if (feedback == null || feedback.isBlank()) {
            throw new IllegalArgumentException(
                    "Please provide feedback when requesting changes.");
        }

        ProjectApproval approval = getClientApproval(
                approvalId, clientId);

        validateWaitingForClient(approval);

        approval.setFeedback(feedback.trim());
        approval.setApprovalStatus("CHANGES_REQUESTED");

        return approvalRepository.save(approval);
    }

    // ADMIN resubmits after completing the requested changes.
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ProjectApproval resubmitForClientReview(Long approvalId) {

        ProjectApproval approval = approvalRepository
                .findById(approvalId)
                .orElseThrow(() ->
                        new RuntimeException("Approval not found."));

        if (!"CHANGES_REQUESTED".equals(
                approval.getApprovalStatus())) {
            throw new IllegalStateException(
                    "The project can only be resubmitted after changes are requested.");
        }

        approval.setApprovalStatus("RESUBMITTED_FOR_REVIEW");

        return approvalRepository.save(approval);
    }

    private ProjectApproval getClientApproval(
            Long approvalId, Long clientId) {

        return approvalRepository
                .findByIdAndClientId(approvalId, clientId)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Approval not found for this client."));
    }

    private void validateWaitingForClient(ProjectApproval approval) {

        String status = approval.getApprovalStatus();

        if (!"SUBMITTED_FOR_REVIEW".equals(status)
                && !"RESUBMITTED_FOR_REVIEW".equals(status)) {
            throw new IllegalStateException(
                    "This project is not currently waiting for client review.");
        }
    }
}
