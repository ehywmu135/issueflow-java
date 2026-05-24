package com.att.tdp.issueflow.dto.project;

import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class UpdateProjectRequest {
    private String name;
    private String description;
    private Long ownerId;
}
