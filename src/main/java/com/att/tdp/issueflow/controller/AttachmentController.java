package com.att.tdp.issueflow.controller;

import com.att.tdp.issueflow.dto.attachment.AttachmentResponse;
import com.att.tdp.issueflow.service.AttachmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/tickets/{ticketId}/attachments")
@RequiredArgsConstructor
public class AttachmentController {

    private final AttachmentService attachmentService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AttachmentResponse upload(@PathVariable Long ticketId,
                                     @RequestParam("file") MultipartFile file) {
        return attachmentService.upload(ticketId, file);
    }

    @DeleteMapping("/{attachmentId}")
    public void delete(@PathVariable Long ticketId,
                       @PathVariable Long attachmentId) {
        attachmentService.delete(ticketId, attachmentId);
    }
}
