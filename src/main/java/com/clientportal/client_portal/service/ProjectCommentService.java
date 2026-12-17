
package com.clientportal.client_portal.service;

import com.clientportal.client_portal.entity.ProjectComment;
import com.clientportal.client_portal.repository.ProjectCommentRepository;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ProjectCommentService {

    private final ProjectCommentRepository commentRepository;

    public ProjectCommentService(
            ProjectCommentRepository commentRepository) {
        this.commentRepository = commentRepository;
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'CLIENT')")
    public List<ProjectComment> getCommentsByProjectId(Long projectId) {
        return commentRepository
                .findByProjectIdOrderByCreatedAtDesc(projectId);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'CLIENT')")
    @Transactional
    public ProjectComment addComment(
            Long projectId,
            Long userId,
            String commentText) {

        if (commentText == null || commentText.isBlank()) {
            throw new IllegalArgumentException("Comment cannot be empty.");
        }

        ProjectComment comment = new ProjectComment();
        comment.setProjectId(projectId);
        comment.setUserId(userId);
        comment.setComment(commentText.trim());
        comment.setCreatedAt(LocalDateTime.now());

        return commentRepository.save(comment);
    }
}
