
package com.clientportal.client_portal.repository;

import com.clientportal.client_portal.entity.Task;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {

    // Find tasks belonging to a particular project
    List<Task> findByProjectId(Long projectId);

    // Find tasks belonging to multiple projects
    List<Task> findByProjectIdIn(List<Long> projectIds);

    // Find only tasks belonging to the logged-in client's projects
    @Query("SELECT t FROM Task t, Project p " +
           "WHERE t.projectId = p.id AND p.clientId = :clientId")
    List<Task> findAllByClientId(@Param("clientId") Long clientId);

    // Verify that a task belongs to the specified client's project
    @Query("SELECT t FROM Task t, Project p " +
           "WHERE t.id = :taskId " +
           "AND t.projectId = p.id " +
           "AND p.clientId = :clientId")
    Optional<Task> findByIdAndClientId(
            @Param("taskId") Long taskId,
            @Param("clientId") Long clientId
    );
}
