package org.example.newstalk.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 질문 요청 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuestionRequest {

    @NotNull(message = "뉴스 ID는 필수입니다")
    private Long newsId;

    @NotBlank(message = "질문은 필수입니다")
    private String question;
}