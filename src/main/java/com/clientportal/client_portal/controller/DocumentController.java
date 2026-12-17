
package com.clientportal.client_portal.controller;

import com.clientportal.client_portal.entity.Client;
import com.clientportal.client_portal.entity.Document;
import com.clientportal.client_portal.entity.User;
import com.clientportal.client_portal.repository.ClientRepository;
import com.clientportal.client_portal.repository.UserRepository;
import com.clientportal.client_portal.service.DocumentService;
import com.clientportal.client_portal.service.ProjectService;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Controller
public class DocumentController {

    private final DocumentService documentService;
    private final ProjectService projectService;
    private final UserRepository userRepository;
    private final ClientRepository clientRepository;

    private final Path uploadDirectory =
            Paths.get("uploads").toAbsolutePath().normalize();

    public DocumentController(
            DocumentService documentService,
            ProjectService projectService,
            UserRepository userRepository,
            ClientRepository clientRepository) {

        this.documentService = documentService;
        this.projectService = projectService;
        this.userRepository = userRepository;
        this.clientRepository = clientRepository;
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN"));
    }

    private Long getCurrentClientId(Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        Client client = clientRepository.findByUserId(user.getId())
                .orElseThrow(() ->
                        new RuntimeException("Client profile not found"));

        return client.getId();
    }

    private User getCurrentUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    private boolean canAccessProject(
            Long projectId, Authentication authentication) {

        if (isAdmin(authentication)) {
            return projectService.getAllProjects().stream()
                    .anyMatch(project ->
                            project.getId().equals(projectId));
        }

        Long clientId = getCurrentClientId(authentication);

        return projectService.getProjectsByClientId(clientId).stream()
                .anyMatch(project ->
                        project.getId().equals(projectId));
    }

    private String getExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf(".");
        return dotIndex >= 0
                ? fileName.substring(dotIndex).toLowerCase()
                : "";
    }

    private boolean isAllowedFile(String extension) {
        String[] allowedExtensions = {
                ".pdf", ".doc", ".docx",
                ".xls", ".xlsx", ".ppt", ".pptx",
                ".txt", ".csv", ".png",
                ".jpg", ".jpeg", ".gif"
        };

        for (String allowed : allowedExtensions) {
            if (allowed.equals(extension)) {
                return true;
            }
        }

        return false;
    }

    private String getSafeOriginalName(MultipartFile file)
            throws IOException {

        String originalName = file.getOriginalFilename();

        if (originalName == null || originalName.isBlank()) {
            throw new IOException("Invalid file name.");
        }

        originalName = originalName.replace("\\", "/");
        originalName = originalName.substring(
                originalName.lastIndexOf("/") + 1);

        if (!isAllowedFile(getExtension(originalName))) {
            throw new IOException("This file type is not allowed.");
        }

        return originalName;
    }

    private Path saveUploadedFile(MultipartFile file)
            throws IOException {

        Files.createDirectories(uploadDirectory);

        String extension = getExtension(getSafeOriginalName(file));
        String storedName = UUID.randomUUID() + extension;

        Path destination = uploadDirectory.resolve(storedName).normalize();

        if (!destination.startsWith(uploadDirectory)) {
            throw new IOException("Invalid file path.");
        }

        Files.copy(file.getInputStream(), destination,
                StandardCopyOption.REPLACE_EXISTING);

        return destination;
    }

    private void deleteStoredFile(String filePath) throws IOException {
        if (filePath == null || filePath.isBlank()) {
            return;
        }

        Path path = Paths.get(filePath).toAbsolutePath().normalize();

        if (path.startsWith(uploadDirectory)) {
            Files.deleteIfExists(path);
        }
    }

    private Document getAccessibleDocument(
            Long id, Authentication authentication) {

        if (isAdmin(authentication)) {
            return documentService.getDocumentById(id)
                    .orElseThrow(() ->
                            new IllegalArgumentException("Document not found."));
        }

        Long clientId = getCurrentClientId(authentication);

        return documentService.getDocumentByIdForClient(id, clientId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Document not found."));
    }

    // DOCUMENT LIST
    @GetMapping("/documents")
    public String viewDocuments(
            Model model, Authentication authentication) {

        boolean admin = isAdmin(authentication);

        if (admin) {
            model.addAttribute("documents",
                    documentService.getAllDocuments());

            model.addAttribute("projects",
                    projectService.getAllProjects());

        } else {
            Long clientId = getCurrentClientId(authentication);

            model.addAttribute("documents",
                    documentService.getDocumentsByClientId(clientId));

            model.addAttribute("projects",
                    projectService.getProjectsByClientId(clientId));
        }

        model.addAttribute("isAdmin", admin);
        model.addAttribute("activePage", "documents");

        return "documents";
    }

    // UPLOAD DOCUMENT - ADMIN AND CLIENT
    @PreAuthorize("hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_CLIENT')")
    @PostMapping("/documents/upload")
    public String uploadDocument(
            @RequestParam("projectId") Long projectId,
            @RequestParam("file") MultipartFile file,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        Path destination = null;

        try {
            if (file.isEmpty()) {
                throw new IOException("Please select a file.");
            }

            if (file.getSize() > 15 * 1024 * 1024) {
                throw new IOException("File size must be below 15 MB.");
            }

            if (!canAccessProject(projectId, authentication)) {
                throw new IOException("Invalid project selection.");
            }

            String originalName = getSafeOriginalName(file);
            destination = saveUploadedFile(file);

            User currentUser = getCurrentUser(authentication);

            Document document = new Document();
            document.setProjectId(projectId);
            document.setUploadedBy(currentUser.getId());
            document.setName(originalName);
            document.setFilePath("uploads/" + destination.getFileName());
            document.setFileSize(file.getSize());

            documentService.saveDocument(document);

            redirectAttributes.addFlashAttribute(
                    "successMessage", "Document uploaded successfully!");

        } catch (Exception e) {
            if (destination != null) {
                try {
                    Files.deleteIfExists(destination);
                } catch (IOException ignored) {
                }
            }

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage() != null
                            ? e.getMessage()
                            : "Unable to upload the document.");
        }

        return "redirect:/documents";
    }

    // EDIT DOCUMENT DETAILS / REPLACE FILE
    @PreAuthorize("hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_CLIENT')")
    @PostMapping("/documents/update/{id}")
    public String updateDocument(
            @PathVariable Long id,
            @RequestParam("name") String name,
            @RequestParam(value = "file", required = false) MultipartFile file,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        Path newFile = null;

        try {
            Document document = getAccessibleDocument(id, authentication);

            if (name == null || name.isBlank()) {
                throw new IOException("Document name cannot be empty.");
            }

            String oldFilePath = document.getFilePath();
            document.setName(name.trim());

            if (file != null && !file.isEmpty()) {
                if (file.getSize() > 15 * 1024 * 1024) {
                    throw new IOException("File size must be below 15 MB.");
                }

                String originalName = getSafeOriginalName(file);
                newFile = saveUploadedFile(file);

                document.setName(originalName);
                document.setFilePath("uploads/" + newFile.getFileName());
                document.setFileSize(file.getSize());
            }

            documentService.saveDocument(document);

            if (newFile != null) {
                try {
                    deleteStoredFile(oldFilePath);
                } catch (IOException ignored) {
                }
            }

            redirectAttributes.addFlashAttribute(
                    "successMessage", "Document updated successfully!");

        } catch (Exception e) {
            if (newFile != null) {
                try {
                    Files.deleteIfExists(newFile);
                } catch (IOException ignored) {
                }
            }

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage() != null
                            ? e.getMessage()
                            : "Unable to update the document.");
        }

        return "redirect:/documents";
    }

    // DOWNLOAD DOCUMENT
    @GetMapping("/documents/download/{id}")
    public ResponseEntity<Resource> downloadDocument(
            @PathVariable Long id,
            Authentication authentication) {

        try {
            Document document = getAccessibleDocument(id, authentication);

            Path filePath = Paths.get(document.getFilePath())
                    .toAbsolutePath().normalize();

            if (!filePath.startsWith(uploadDirectory)) {
                return ResponseEntity.notFound().build();
            }

            Resource resource = new UrlResource(filePath.toUri());

            if (!resource.exists() || !resource.isReadable()) {
                return ResponseEntity.notFound().build();
            }

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header(
                            HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"" +
                                    document.getName().replace("\"", "") +
                                    "\"")
                    .body(resource);

        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    // DELETE DOCUMENT - CLIENT ONLY
    @PreAuthorize("hasAuthority('ROLE_CLIENT')")
    @PostMapping("/documents/delete/{id}")
    public String deleteDocument(
            @PathVariable Long id,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            Long clientId = getCurrentClientId(authentication);

            Document document = documentService
                    .getDocumentByIdForClient(id, clientId)
                    .orElseThrow(() ->
                            new IllegalArgumentException("Document not found."));

            deleteStoredFile(document.getFilePath());
            documentService.deleteDocument(id);

            redirectAttributes.addFlashAttribute(
                    "successMessage", "Document deleted successfully!");

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage() != null
                            ? e.getMessage()
                            : "Unable to delete the document.");
        }

        return "redirect:/documents";
    }
}
