
package com.clientportal.client_portal.repository;

import com.clientportal.client_portal.entity.Document;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DocumentRepository extends JpaRepository<Document, Long> {

    List<Document> findByProjectId(Long projectId);

    // Fetch only documents belonging to a specific client's projects
    @Query("SELECT d FROM Document d, Project p " +
           "WHERE d.projectId = p.id " +
           "AND p.clientId = :clientId")
    List<Document> findAllByClientId(
            @Param("clientId") Long clientId);

    // Verify document ownership before allowing a client to download it
    @Query("SELECT d FROM Document d, Project p " +
           "WHERE d.id = :documentId " +
           "AND d.projectId = p.id " +
           "AND p.clientId = :clientId")
    Optional<Document> findByIdAndClientId(
            @Param("documentId") Long documentId,
            @Param("clientId") Long clientId);
}
