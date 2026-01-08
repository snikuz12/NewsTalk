package org.example.newstalk.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * 질문-답변 캐싱 Entity (순수 데이터 모델)
 */
@Entity
@Table(name = "question_answer",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_news_question",
                columnNames = {"news_id", "normalized_question"}
        ),
        indexes = {
                @Index(name = "idx_qa_news_normalized", columnList = "news_id, normalized_question"),
                @Index(name = "idx_qa_expires_at", columnList = "expires_at"),
                @Index(name = "idx_qa_is_faq", columnList = "is_faq")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuestionAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "news_id", nullable = false)
    private News news;

    @Column(name = "normalized_question", nullable = false, length = 200)
    private String normalizedQuestion;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String answer;

    @Column(name = "is_faq", nullable = false)
    @Builder.Default
    private Boolean isFaq = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @PrePersist
    public void prePersist() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.expiresAt == null) {
            this.expiresAt = this.createdAt.plusDays(3);
        }
    }
}