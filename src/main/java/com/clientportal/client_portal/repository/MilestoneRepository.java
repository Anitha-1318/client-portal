
package com.clientportal.client_portal.repository;

import com.clientportal.client_portal.entity.Milestone;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MilestoneRepository extends JpaRepository<Milestone, Long> {

    // Get milestones belonging to a particular project
    List<Milestone> findByProjectId(Long projectId);

    // Get milestones belonging to multiple projects
    List<Milestone> findByProjectIdIn(List<Long> projectIds);

    // Get only milestones belonging to the logged-in client's projects
    @Query("SELECT m FROM Milestone m, Project p " +
           "WHERE m.projectId = p.id AND p.clientId = :clientId")
    List<Milestone> findAllByClientId(@Param("clientId") Long clientId);

    // Check whether a milestone belongs to one of the client's projects
    @Query("SELECT m FROM Milestone m, Project p " +
           "WHERE m.id = :milestoneId " +
           "AND m.projectId = p.id " +
           "AND p.clientId = :clientId")
    Optional<Milestone> findByIdAndClientId(
            @Param("milestoneId") Long milestoneId,
            @Param("clientId") Long clientId
    );
}
