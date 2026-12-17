
package com.clientportal.client_portal.repository;

import com.clientportal.client_portal.entity.ProjectComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectCommentRepository
        extends JpaRepository<ProjectComment, Long> {

    List<ProjectComment> findByProjectIdOrderByCreatedAtDesc(Long projectId);

}
