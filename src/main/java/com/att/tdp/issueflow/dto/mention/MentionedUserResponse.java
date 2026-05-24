package com.att.tdp.issueflow.dto.mention;

import com.att.tdp.issueflow.entity.User;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class MentionedUserResponse {

    private Long id;
    private String username;
    private String fullName;

    public static MentionedUserResponse from(User user) {
        return new MentionedUserResponse(user.getId(), user.getUsername(), user.getFullName());
    }
}
