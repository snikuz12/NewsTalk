package org.example.newstalk.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.newstalk.entity.News;
import org.example.newstalk.repository.NewsRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * 뉴스 비즈니스 로직 Service (요약 제거 버전)
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NewsService {

    private final NewsRepository newsRepository;

    /**
     * 뉴스 저장
     */
    @Transactional
    public News saveNews(News news) {
        // URL 중복 체크
        if (newsRepository.existsByUrl(news.getUrl())) {
            log.debug("이미 존재하는 뉴스: {}", news.getUrl());
            return null;
        }

        return newsRepository.save(news);
    }

    /**
     * 뉴스 ID로 조회
     */
    public Optional<News> findById(Long id) {
        return newsRepository.findById(id);
    }

    /**
     * 뉴스 URL로 조회
     */
    public Optional<News> findByUrl(String url) {
        return newsRepository.findByUrl(url);
    }

    /**
     * 분야별 뉴스 조회 (페이징)
     */
    public Page<News> findByCategory(String category, Pageable pageable) {
        return newsRepository.findByCategoryOrderByCrawledAtDesc(category, pageable);
    }

    /**
     * 전체 뉴스 조회 (페이징)
     */
    public Page<News> findAll(Pageable pageable) {
        return newsRepository.findAllByOrderByCrawledAtDesc(pageable);
    }

    /**
     * 최근 뉴스 조회
     */
    public List<News> findRecentNews(int limit) {
        return newsRepository.findRecentNews(limit);
    }

    /**
     * 분야별 최신 뉴스 조회
     */
    public List<News> findRecentNewsByCategory(String category, int limit) {
        return newsRepository.findRecentNewsByCategory(category, limit);
    }

    /**
     * URL 중복 체크
     */
    public boolean existsByUrl(String url) {
        return newsRepository.existsByUrl(url);
    }

    /**
     * 분야별 뉴스 개수 통계
     */
    public List<Object[]> countByCategory() {
        return newsRepository.countByCategory();
    }
}