
package com.clientportal.client_portal.service;

import com.clientportal.client_portal.entity.Document;
import com.clientportal.client_portal.repository.DocumentRepository;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class DocumentService {

    private final DocumentRepository documentRepository;

    public DocumentService(DocumentRepository documentRepository) {
        this.documentRepository = documentRepository;
    }

    // Both Admin and Client can save or update documents.
    @PreAuthorize("hasAnyRole('ADMIN', 'CLIENT')")
    public Document saveDocument(Document document) {
        return documentRepository.save(document);
    }

    // Admin can view all documents.
    @PreAuthorize("hasRole('ADMIN')")
    public List<Document> getAllDocuments() {
        return documentRepository.findAll();
    }

    // Client can view only documents belonging to their projects.
    @PreAuthorize("hasRole('CLIENT')")
    public List<Document> getDocumentsByClientId(Long clientId) {
        return documentRepository.findAllByClientId(clientId);
    }

    // Admin can retrieve any document.
    @PreAuthorize("hasRole('ADMIN')")
    public Optional<Document> getDocumentById(Long id) {
        return documentRepository.findById(id);
    }

    // Client can retrieve only their own document.
    @PreAuthorize("hasRole('CLIENT')")
    public Optional<Document> getDocumentByIdForClient(
            Long documentId, Long clientId) {

        return documentRepository.findByIdAndClientId(
                documentId, clientId);
    }

    // Only Client can delete documents.
    @PreAuthorize("hasRole('CLIENT')")
    public void deleteDocument(Long id) {
        documentRepository.deleteById(id);
    }
}
