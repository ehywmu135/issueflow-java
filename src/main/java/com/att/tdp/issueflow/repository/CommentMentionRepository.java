package com.att.tdp.issueflow.repository;

import com.att.tdp.issueflow.entity.CommentMention;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CommentMentionRepository extends JpaRepository<CommentMention, Long> {
    List<CommentMention> findByComment_Id(Long commentId);
    void deleteByComment_Id(Long commentId);
    @Query("SELECT cm FROM CommentMention cm WHERE cm.user.id = :userId ORDER BY cm.comment.createdAt DESC")
    Page<CommentMention> findByUserIdNewestFirst(@Param("userId") Long userId, Pageable pageable);
}
