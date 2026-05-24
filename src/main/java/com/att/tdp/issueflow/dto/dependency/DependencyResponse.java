package com.att.tdp.issueflow.dto.dependency;

import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.enums.TicketStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class DependencyResponse {

    private Long id;
    private String title;
    private TicketStatus status;

    public static DependencyResponse from(Ticket blocker) {
        return new DependencyResponse(blocker.getId(), blocker.getTitle(), blocker.getStatus());
    }
}
