package org.example.newstalk.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 질문 응답 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuestionResponse {

    private Long newsId;
    private String question;
    private String answer;
    private boolean fromCache;  // 캐시에서 가져왔는지 여부

    public static QuestionResponse of(Long newsId, String question, String answer, boolean fromCache) {
        return QuestionResponse.builder()
                .newsId(newsId)
                .question(question)
                .answer(answer)
                .fromCache(fromCache)
                .build();
    }
}