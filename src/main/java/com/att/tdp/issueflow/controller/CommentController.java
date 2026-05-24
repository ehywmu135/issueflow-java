package com.att.tdp.issueflow.controller;

import com.att.tdp.issueflow.dto.comment.CommentResponse;
import com.att.tdp.issueflow.dto.comment.CreateCommentRequest;
import com.att.tdp.issueflow.dto.comment.UpdateCommentRequest;
import com.att.tdp.issueflow.service.CommentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/tickets/{ticketId}/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @GetMapping
    public List<CommentResponse> getByTicket(@PathVariable Long ticketId) {
        return commentService.getByTicket(ticketId);
    }

    @PostMapping
    public CommentResponse create(@PathVariable Long ticketId,
                                  @Valid @RequestBody CreateCommentRequest request) {
        return commentService.create(ticketId, request);
    }

    @PatchMapping("/{commentId}")
    public CommentResponse update(@PathVariable Long ticketId,
                                  @PathVariable Long commentId,
                                  @RequestBody UpdateCommentRequest request) {
        return commentService.update(ticketId, commentId, request);
    }

    @DeleteMapping("/{commentId}")
    public void delete(@PathVariable Long ticketId, @PathVariable Long commentId) {
        commentService.delete(ticketId, commentId);
    }
}
