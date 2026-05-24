package com.att.tdp.issueflow.repository;

import com.att.tdp.issueflow.entity.CommentMention;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Data access for {@link com.att.tdp.issueflow.entity.CommentMention} join records.
 *
 * Supports bulk deletion by comment (used when a comment is updated — old mentions are
 * wiped and re-derived from the new content) and paginated retrieval of all comments in
 * which a specific user was mentioned, ordered newest-first.
 */
public interface CommentMentionRepository extends JpaRepository<CommentMention, Long> {
    List<CommentMention> findByComment_Id(Long commentId);
    void deleteByComment_Id(Long commentId);
    /** Returns comment mentions for a user, sorted by comment creation time descending. */
    @Query("SELECT cm FROM CommentMention cm WHERE cm.user.id = :userId ORDER BY cm.comment.createdAt DESC")
    Page<CommentMention> findByUserIdNewestFirst(@Param("userId") Long userId, Pageable pageable);
}
