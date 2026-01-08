package org.example.newstalk.controller;


import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.newstalk.dto.ApiResponse;
import org.example.newstalk.dto.QuestionRequest;
import org.example.newstalk.dto.QuestionResponse;
import org.example.newstalk.service.QuestionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 질문-답변 REST API Controller
 */
@Slf4j
@RestController
@RequestMapping("/api/questions")
@RequiredArgsConstructor
public class QuestionController {

    private final QuestionService questionService;

    /**
     * 질문하기 (캐싱 적용)
     * POST /api/questions
     *
     * Request Body:
     * {
     *   "newsId": 1,
     *   "question": "왜 체포됐어?"
     * }
     */
    @PostMapping
    public ResponseEntity<ApiResponse<QuestionResponse>> askQuestion(
            @Valid @RequestBody QuestionRequest request
    ) {
        log.info("질문 요청: newsId={}, question={}", request.getNewsId(), request.getQuestion());

        // 뉴스 관련성 검증 (선택적)
        boolean isRelated = questionService.isQuestionRelatedToNews(
                request.getQuestion(),
                request.getNewsId()
        );

        if (!isRelated) {
            return ResponseEntity.ok(
                    ApiResponse.error("해당 뉴스와 관련없는 질문입니다")
            );
        }

        // 답변 가져오기 (캐싱 적용)
        String answer = questionService.getAnswer(
                request.getNewsId(),
                request.getQuestion()
        );

        // TODO: 캐시 히트 여부 추적
        QuestionResponse response = QuestionResponse.of(
                request.getNewsId(),
                request.getQuestion(),
                answer,
                false  // 나중에 캐시 히트 여부 추가
        );

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * 캐시 히트율 조회
     * GET /api/questions/cache-stats
     */
    @GetMapping("/cache-stats")
    public ResponseEntity<ApiResponse<Double>> getCacheHitRate() {
        double hitRate = questionService.calculateCacheHitRate();

        return ResponseEntity.ok(
                ApiResponse.success("캐시 히트율: " + hitRate + "%", hitRate)
        );
    }

    /**
     * 만료된 캐시 삭제 (수동 트리거)
     * DELETE /api/questions/expired-cache
     */
    @DeleteMapping("/expired-cache")
    public ResponseEntity<ApiResponse<Integer>> deleteExpiredCache() {
        int deleted = questionService.deleteExpiredCache();

        return ResponseEntity.ok(
                ApiResponse.success("만료된 캐시 " + deleted + "개 삭제", deleted)
        );
    }
}