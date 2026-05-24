package com.att.tdp.issueflow.dto.comment;

import com.att.tdp.issueflow.dto.mention.MentionedUserResponse;
import com.att.tdp.issueflow.entity.Comment;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class CommentResponse {

    private Long id;
    private Long ticketId;
    private Long authorId;
    private String content;
    private List<MentionedUserResponse> mentionedUsers;

    public static CommentResponse from(Comment comment, List<MentionedUserResponse> mentions) {
        return new CommentResponse(
                comment.getId(),
                comment.getTicket().getId(),
                comment.getAuthor().getId(),
                comment.getContent(),
                mentions
        );
    }
}
