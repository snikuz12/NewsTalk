package org.example.newstalk.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.newstalk.dto.ApiResponse;
import org.example.newstalk.dto.NewsDetailResponse;
import org.example.newstalk.dto.NewsResponse;
import org.example.newstalk.entity.News;
import org.example.newstalk.entity.QuestionAnswer;
import org.example.newstalk.service.NewsService;
import org.example.newstalk.service.QuestionService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 뉴스 REST API Controller (요약 제거 버전)
 */
@Slf4j
@RestController
@RequestMapping("/api/news")
@RequiredArgsConstructor
public class NewsController {

    private final NewsService newsService;
    private final QuestionService questionService;

    /**
     * 전체 뉴스 목록 조회 (페이징)
     * GET /api/news?page=0&size=20
     */
    @GetMapping
    public ResponseEntity<ApiResponse<Page<NewsResponse>>> getAllNews(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        Page<News> newsPage = newsService.findAll(pageable);

        Page<NewsResponse> responsePage = newsPage.map(NewsResponse::from);

        return ResponseEntity.ok(ApiResponse.success(responsePage));
    }

    /**
     * 분야별 뉴스 조회 (페이징)
     * GET /api/news/category/정치?page=0&size=20
     */
    @GetMapping("/category/{category}")
    public ResponseEntity<ApiResponse<Page<NewsResponse>>> getNewsByCategory(
            @PathVariable String category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        Page<News> newsPage = newsService.findByCategory(category, pageable);

        Page<NewsResponse> responsePage = newsPage.map(NewsResponse::from);

        return ResponseEntity.ok(ApiResponse.success(responsePage));
    }

    /**
     * 뉴스 상세 조회 (FAQ 포함)
     * GET /api/news/1
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<NewsDetailResponse>> getNewsDetail(
            @PathVariable Long id
    ) {
        News news = newsService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("뉴스를 찾을 수 없습니다: " + id));

        // FAQ 조회
        List<QuestionAnswer> faqs = questionService.findFAQByNewsId(id);

        NewsDetailResponse response = NewsDetailResponse.from(news, faqs);

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * 최근 뉴스 조회
     * GET /api/news/recent?limit=10
     */
    @GetMapping("/recent")
    public ResponseEntity<ApiResponse<List<NewsResponse>>> getRecentNews(
            @RequestParam(defaultValue = "10") int limit
    ) {
        List<News> newsList = newsService.findRecentNews(limit);

        List<NewsResponse> responses = newsList.stream()
                .map(NewsResponse::from)
                .collect(Collectors.toList());

        return ResponseEntity.ok(ApiResponse.success(responses));
    }

    /**
     * 분야별 최신 뉴스 조회
     * GET /api/news/category/정치/recent?limit=5
     */
    @GetMapping("/category/{category}/recent")
    public ResponseEntity<ApiResponse<List<NewsResponse>>> getRecentNewsByCategory(
            @PathVariable String category,
            @RequestParam(defaultValue = "5") int limit
    ) {
        List<News> newsList = newsService.findRecentNewsByCategory(category, limit);

        List<NewsResponse> responses = newsList.stream()
                .map(NewsResponse::from)
                .collect(Collectors.toList());

        return ResponseEntity.ok(ApiResponse.success(responses));
    }

    /**
     * FAQ 생성 (수동 트리거)
     * POST /api/news/1/faq
     */
    @PostMapping("/{id}/faq")
    public ResponseEntity<ApiResponse<String>> generateFAQ(
            @PathVariable Long id
    ) {
        questionService.generateFAQ(id);

        return ResponseEntity.ok(
                ApiResponse.success("FAQ가 생성되었습니다", null)
        );
    }
}