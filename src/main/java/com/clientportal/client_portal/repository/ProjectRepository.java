
package com.clientportal.client_portal.repository;

import com.clientportal.client_portal.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {

    // Fetch projects belonging to a specific client
    List<Project> findByClientId(Long clientId);

    // Fetch a project only if it belongs to the specified client
    Optional<Project> findByIdAndClientId(Long id, Long clientId);
}
