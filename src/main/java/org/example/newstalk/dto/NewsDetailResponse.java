package org.example.newstalk.dto;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.example.newstalk.entity.News;
import org.example.newstalk.entity.QuestionAnswer;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 뉴스 상세 응답 DTO (FAQ 포함)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NewsDetailResponse {

    private Long id;
    private String title;
    private String content;
    private String summary;
    private String url;
    private String category;
    private String source;
    private LocalDateTime publishedAt;
    private LocalDateTime crawledAt;
    private List<FAQResponse> faqs;

    /**
     * Entity -> DTO 변환
     */
    public static NewsDetailResponse from(News news, List<QuestionAnswer> faqs) {
        return NewsDetailResponse.builder()
                .id(news.getId())
                .title(news.getTitle())
                .content(news.getContent())
                .summary(news.getSummary())
                .url(news.getUrl())
                .category(news.getCategory())
                .source(news.getSource())
                .publishedAt(news.getPublishedAt())
                .crawledAt(news.getCrawledAt())
                .faqs(faqs.stream()
                        .map(FAQResponse::from)
                        .collect(Collectors.toList()))
                .build();
    }

    /**
     * FAQ 응답
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class FAQResponse {
        private String question;
        private String answer;

        public static FAQResponse from(QuestionAnswer qa) {
            return FAQResponse.builder()
                    .question(qa.getNormalizedQuestion())
                    .answer(qa.getAnswer())
                    .build();
        }
    }
}