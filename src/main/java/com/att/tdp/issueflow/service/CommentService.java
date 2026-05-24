package com.att.tdp.issueflow.service;

import com.att.tdp.issueflow.dto.comment.CommentResponse;
import com.att.tdp.issueflow.dto.comment.CreateCommentRequest;
import com.att.tdp.issueflow.dto.comment.UpdateCommentRequest;
import com.att.tdp.issueflow.dto.mention.MentionPageResponse;
import com.att.tdp.issueflow.dto.mention.MentionedUserResponse;
import com.att.tdp.issueflow.entity.Comment;
import com.att.tdp.issueflow.entity.CommentMention;
import com.att.tdp.issueflow.entity.Ticket;
import com.att.tdp.issueflow.entity.User;
import com.att.tdp.issueflow.enums.AuditAction;
import com.att.tdp.issueflow.enums.AuditActor;
import com.att.tdp.issueflow.enums.AuditEntityType;
import com.att.tdp.issueflow.exception.BadRequestException;
import com.att.tdp.issueflow.exception.ResourceNotFoundException;
import com.att.tdp.issueflow.repository.CommentMentionRepository;
import com.att.tdp.issueflow.repository.CommentRepository;
import com.att.tdp.issueflow.repository.TicketRepository;
import com.att.tdp.issueflow.repository.UserRepository;
import com.att.tdp.issueflow.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentRepository commentRepository;
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final CommentMentionRepository commentMentionRepository;
    private final AuditLogService auditLogService;

    public List<CommentResponse> getByTicket(Long ticketId) {
        findTicketOrThrow(ticketId);
        return commentRepository.findByTicket_Id(ticketId).stream()
                .map(c -> CommentResponse.from(c, getMentions(c.getId())))
                .toList();
    }

    @Transactional
    public CommentResponse create(Long ticketId, CreateCommentRequest req) {
        Ticket ticket = findTicketOrThrow(ticketId);
        User author = findUserOrThrow(req.getAuthorId());

        Comment comment = new Comment();
        comment.setTicket(ticket);
        comment.setAuthor(author);
        comment.setContent(req.getContent());

        Comment saved = commentRepository.save(comment);
        saveMentions(saved, saved.getContent());
        auditLogService.log(AuditAction.CREATE, AuditEntityType.COMMENT, saved.getId(), req.getAuthorId(), AuditActor.USER);
        return CommentResponse.from(saved, getMentions(saved.getId()));
    }

    @Transactional
    public CommentResponse update(Long ticketId, Long commentId, UpdateCommentRequest req) {
        findTicketOrThrow(ticketId);
        Comment comment = findCommentOrThrow(commentId);

        if (!comment.getTicket().getId().equals(ticketId)) {
            throw new BadRequestException("Comment " + commentId + " does not belong to ticket " + ticketId);
        }

        if (req.getContent() != null) {
            comment.setContent(req.getContent());
            commentMentionRepository.deleteByComment_Id(commentId);
        }

        Comment saved = commentRepository.save(comment);

        if (req.getContent() != null) {
            saveMentions(saved, saved.getContent());
        }

        auditLogService.log(AuditAction.UPDATE, AuditEntityType.COMMENT, commentId, SecurityUtils.getCurrentUserId(), AuditActor.USER);
        return CommentResponse.from(saved, getMentions(saved.getId()));
    }

    public void delete(Long ticketId, Long commentId) {
        findTicketOrThrow(ticketId);
        Comment comment = findCommentOrThrow(commentId);

        if (!comment.getTicket().getId().equals(ticketId)) {
            throw new BadRequestException("Comment " + commentId + " does not belong to ticket " + ticketId);
        }

        commentRepository.deleteById(commentId);
        auditLogService.log(AuditAction.DELETE, AuditEntityType.COMMENT, commentId, SecurityUtils.getCurrentUserId(), AuditActor.USER);
    }

    public MentionPageResponse getMentionsForUser(Long userId, int page, int pageSize) {
        findUserOrThrow(userId);
        Pageable pageable = PageRequest.of(page - 1, pageSize);
        Page<CommentMention> mentionPage = commentMentionRepository.findByUserIdNewestFirst(userId, pageable);
        List<CommentResponse> data = mentionPage.getContent().stream()
                .map(m -> CommentResponse.from(m.getComment(), getMentions(m.getComment().getId())))
                .toList();
        return new MentionPageResponse(data, mentionPage.getTotalElements(), page);
    }

    private void saveMentions(Comment comment, String content) {
        Set<String> usernames = extractMentionedUsernames(content);
        for (String username : usernames) {
            userRepository.findByUsernameIgnoreCase(username).ifPresent(user -> {
                CommentMention mention = new CommentMention();
                mention.setComment(comment);
                mention.setUser(user);
                commentMentionRepository.save(mention);
            });
        }
    }

    private List<MentionedUserResponse> getMentions(Long commentId) {
        return commentMentionRepository.findByComment_Id(commentId).stream()
                .map(m -> MentionedUserResponse.from(m.getUser()))
                .toList();
    }

    private Set<String> extractMentionedUsernames(String content) {
        Set<String> usernames = new HashSet<>();
        Matcher m = Pattern.compile("@(\\w+)").matcher(content);
        while (m.find()) usernames.add(m.group(1));
        return usernames;
    }

    private Ticket findTicketOrThrow(Long id) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + id));
        if (ticket.isDeleted()) throw new ResourceNotFoundException("Ticket not found with id: " + id);
        return ticket;
    }

    private User findUserOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    private Comment findCommentOrThrow(Long id) {
        return commentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Comment not found with id: " + id));
    }
}
