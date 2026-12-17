
package com.clientportal.client_portal.repository;

import com.clientportal.client_portal.entity.ProjectApproval;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectApprovalRepository
        extends JpaRepository<ProjectApproval, Long> {

    List<ProjectApproval> findByProjectIdOrderByCreatedAtDesc(Long projectId);

    List<ProjectApproval> findByClientIdOrderByCreatedAtDesc(Long clientId);

    Optional<ProjectApproval> findByIdAndClientId(Long id, Long clientId);

    Optional<ProjectApproval> findByProjectIdAndClientId(
            Long projectId, Long clientId);
}
