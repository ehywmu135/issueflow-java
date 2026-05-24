package com.att.tdp.issueflow.service;

import com.att.tdp.issueflow.dto.attachment.AttachmentResponse;
import com.att.tdp.issueflow.entity.Attachment;
import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.exception.BadRequestException;
import com.att.tdp.issueflow.exception.ResourceNotFoundException;
import com.att.tdp.issueflow.repository.AttachmentRepository;
import com.att.tdp.issueflow.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

/**
 * Manages file attachments for tickets.
 *
 * Uploaded files are validated against an allowed MIME-type list and stored on disk with
 * a UUID prefix to avoid filename collisions. The absolute storage path is persisted in
 * the database. On delete, both the database record and the physical file are removed.
 * Operations on soft-deleted tickets are rejected with 404.
 */
@Service
@RequiredArgsConstructor
public class AttachmentService {

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "image/png", "image/jpeg", "application/pdf", "text/plain"
    );

    private final AttachmentRepository attachmentRepository;
    private final TicketRepository ticketRepository;

    @Value("${attachment.upload-dir}")
    private String uploadDir;

    public AttachmentResponse upload(Long ticketId, MultipartFile file) {
        Ticket ticket = findTicketOrThrow(ticketId);

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType)) {
            throw new BadRequestException(
                    "Unsupported file type. Allowed types: image/png, image/jpeg, application/pdf, text/plain");
        }

        String originalFilename = file.getOriginalFilename() != null ? file.getOriginalFilename() : "file";
        String storageFilename = UUID.randomUUID() + "_" + originalFilename;

        Path uploadPath = Paths.get(uploadDir);
        try {
            Files.createDirectories(uploadPath);
            Files.copy(file.getInputStream(), uploadPath.resolve(storageFilename), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("Failed to store file: " + e.getMessage(), e);
        }

        Attachment attachment = new Attachment();
        attachment.setTicket(ticket);
        attachment.setFilename(originalFilename);
        attachment.setContentType(contentType);
        attachment.setStoragePath(uploadPath.resolve(storageFilename).toString());

        Attachment saved = attachmentRepository.save(attachment);
        return AttachmentResponse.from(saved);
    }

    public void delete(Long ticketId, Long attachmentId) {
        findTicketOrThrow(ticketId);
        Attachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Attachment not found with id: " + attachmentId));

        if (!attachment.getTicket().getId().equals(ticketId)) {
            throw new BadRequestException("Attachment " + attachmentId + " does not belong to ticket " + ticketId);
        }

        try {
            Files.deleteIfExists(Paths.get(attachment.getStoragePath()));
        } catch (IOException e) {
            throw new RuntimeException("Failed to delete file: " + e.getMessage(), e);
        }

        attachmentRepository.deleteById(attachmentId);
    }

    private Ticket findTicketOrThrow(Long id) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + id));
        if (ticket.isDeleted()) throw new ResourceNotFoundException("Ticket not found with id: " + id);
        return ticket;
    }
}
