package com.att.tdp.issueflow.dto.dependency;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class AddDependencyRequest {

    @NotNull(message = "blockedBy is required")
    private Long blockedBy;
}
