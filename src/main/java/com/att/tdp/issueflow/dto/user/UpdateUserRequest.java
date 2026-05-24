package com.att.tdp.issueflow.dto.user;

import com.att.tdp.issueflow.enums.UserRole;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class UpdateUserRequest {
    private String fullName;
    private UserRole role;
}
