package org.example.newstalk.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.example.newstalk.entity.News;

import java.time.LocalDateTime;

/**
 * 뉴스 응답 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NewsResponse {

    private Long id;
    private String title;
    private String summary;
    private String url;
    private String category;
    private String source;
    private LocalDateTime publishedAt;
    private LocalDateTime crawledAt;

    /**
     * Entity -> DTO 변환
     */
    public static NewsResponse from(News news) {
        return NewsResponse.builder()
                .id(news.getId())
                .title(news.getTitle())
                .summary(news.getSummary())
                .url(news.getUrl())
                .category(news.getCategory())
                .source(news.getSource())
                .publishedAt(news.getPublishedAt())
                .crawledAt(news.getCrawledAt())
                .build();
    }
}