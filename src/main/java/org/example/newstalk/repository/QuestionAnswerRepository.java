package org.example.newstalk.repository;

import org.example.newstalk.entity.QuestionAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 질문-답변 Repository
 */
@Repository
public interface QuestionAnswerRepository extends JpaRepository<QuestionAnswer, Long> {

    /**
     * 유효한 캐시 조회 (만료되지 않은 것만)
     * 캐싱의 핵심!
     */
    @Query("SELECT qa FROM QuestionAnswer qa WHERE qa.news.id = :newsId AND qa.normalizedQuestion = :question AND qa.expiresAt > :now")
    Optional<QuestionAnswer> findValidCache(
            @Param("newsId") Long newsId,
            @Param("question") String question,
            @Param("now") LocalDateTime now
    );

    /**
     * 특정 뉴스의 FAQ 조회
     */
    List<QuestionAnswer> findByNewsIdAndIsFaqTrue(Long newsId);

    /**
     * 특정 뉴스의 FAQ 개수
     */
    long countByNewsIdAndIsFaqTrue(Long newsId);

    /**
     * 특정 뉴스의 모든 질문-답변 조회 (최신순)
     */
    List<QuestionAnswer> findByNewsIdOrderByCreatedAtDesc(Long newsId);

    /**
     * 만료된 캐시 삭제 (스케줄러에서 사용)
     */
    @Modifying
    @Query("DELETE FROM QuestionAnswer qa WHERE qa.expiresAt < :now")
    int deleteExpiredCache(@Param("now") LocalDateTime now);

    /**
     * 전체 FAQ 개수 (캐시 히트율 계산용)
     */
    long countByIsFaqTrue();
}