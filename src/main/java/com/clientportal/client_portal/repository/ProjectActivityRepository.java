
package com.clientportal.client_portal.repository;

import com.clientportal.client_portal.entity.ProjectActivity;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectActivityRepository
        extends JpaRepository<ProjectActivity, Long> {

    // ADMIN: Fetch the latest 10 activities across all projects
    List<ProjectActivity> findTop10ByOrderByCreatedAtDesc();

    // CLIENT: Fetch activities only from their own projects
    @Query("SELECT a FROM ProjectActivity a, Project p " +
           "WHERE a.projectId = p.id " +
           "AND p.clientId = :clientId " +
           "ORDER BY a.createdAt DESC")
    List<ProjectActivity> findByClientId(
            @Param("clientId") Long clientId,
            Pageable pageable
    );
}
