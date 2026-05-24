package com.att.tdp.issueflow.dto.mention;

import com.att.tdp.issueflow.dto.comment.CommentResponse;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class MentionPageResponse {

    private List<CommentResponse> data;
    private long total;
    private int page;
}
