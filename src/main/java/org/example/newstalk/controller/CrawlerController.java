package org.example.newstalk.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.newstalk.dto.ApiResponse;
import org.example.newstalk.service.CrawlerService;
import org.example.newstalk.service.QuestionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 크롤링 API Controller (요약 제거 버전)
 */
@Slf4j
@RestController
@RequestMapping("/api/crawler")
@RequiredArgsConstructor
public class CrawlerController {

    private final CrawlerService crawlerService;
    private final QuestionService questionService;

    /**
     * 전체 분야 크롤링
     */
    @PostMapping("/crawl-all")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> crawlAll() {
        log.info("전체 크롤링 시작");

        Map<String, Integer> result = crawlerService.crawlAllCategories();

        int total = result.values().stream().mapToInt(Integer::intValue).sum();

        return ResponseEntity.ok(
                ApiResponse.success("크롤링 완료: 총 " + total + "개", result)
        );
    }

    /**
     * 특정 분야 크롤링
     */
    @PostMapping("/crawl")
    public ResponseEntity<ApiResponse<Integer>> crawlCategory(
            @RequestParam String category
    ) {
        log.info("{} 크롤링 시작", category);

        int count = crawlerService.crawlCategory(category);

        return ResponseEntity.ok(
                ApiResponse.success(category + " 크롤링 완료: " + count + "개", count)
        );
    }

    /**
     * 크롤링 + FAQ 자동 생성 (요약 제거!)
     */
    @PostMapping("/crawl-and-generate-faq")
    public ResponseEntity<ApiResponse<Map<String, Object>>> crawlAndGenerateFaq() {
        log.info("========================================");
        log.info("=== 크롤링 + FAQ 자동 생성 시작 ===");
        log.info("========================================");

        // 1. 크롤링
        log.info("Step 1/2: 크롤링 시작");
        Map<String, Integer> crawlResult = crawlerService.crawlAllCategories();
        int totalNews = crawlResult.values().stream().mapToInt(Integer::intValue).sum();
        log.info("✅ Step 1/2 완료: {}개 뉴스 수집", totalNews);

        // 2. FAQ 생성 (원문 기반)
        log.info("Step 2/2: FAQ 생성 시작");
        int faqCount = questionService.autoGenerateFaqsForAllNews();
        log.info("✅ Step 2/2 완료: {}개 FAQ 생성", faqCount);

        // 결과 정리
        Map<String, Object> result = new HashMap<>();
        result.put("뉴스_크롤링", crawlResult);
        result.put("총_뉴스_수", totalNews);
        result.put("생성된_FAQ_수", faqCount);

        log.info("========================================");
        log.info("=== 전체 작업 완료 ===");
        log.info("뉴스: {}개, FAQ: {}개", totalNews, faqCount);
        log.info("========================================");

        return ResponseEntity.ok(
                ApiResponse.success("크롤링, FAQ 생성 완료", result)
        );
    }
}