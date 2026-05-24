package com.att.tdp.issueflow.dto.attachment;

import com.att.tdp.issueflow.entity.Attachment;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AttachmentResponse {

    private Long id;
    private Long ticketId;
    private String filename;
    private String contentType;

    public static AttachmentResponse from(Attachment attachment) {
        return new AttachmentResponse(
                attachment.getId(),
                attachment.getTicket().getId(),
                attachment.getFilename(),
                attachment.getContentType()
        );
    }
}
