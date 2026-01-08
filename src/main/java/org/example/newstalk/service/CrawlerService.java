package org.example.newstalk.service;

import org.example.newstalk.entity.News;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 네이버 뉴스 크롤링 비즈니스 로직 Service (요약 제거 버전)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CrawlerService {

    private final NewsService newsService;

    @Value("${crawling.naver.base-url}")
    private String baseUrl;

    @Value("${crawling.naver.user-agent}")
    private String userAgent;

    @Value("${crawling.naver.delay-ms}")
    private int delayMs;

    @Value("${crawling.naver.max-retry}")
    private int maxRetry;

    @Value("${crawling.naver.articles-per-category}")
    private int articlesPerCategory;

    // 네이버 뉴스 분야 코드
    private static final Map<String, String> CATEGORY_CODES = new HashMap<>() {{
        put("정치", "100");
        put("경제", "101");
        put("사회", "102");
        put("생활문화", "103");
        put("세계", "104");
        put("IT과학", "105");
    }};

    /**
     * 전체 분야 크롤링
     */
    public Map<String, Integer> crawlAllCategories() {
        Map<String, Integer> result = new HashMap<>();

        for (String category : CATEGORY_CODES.keySet()) {
            try {
                int count = crawlCategory(category);
                result.put(category, count);

                log.info("{} 크롤링 완료: {}개", category, count);

                // 분야 간 딜레이
                Thread.sleep(21000);

            } catch (Exception e) {
                log.error("{} 크롤링 실패", category, e);
                result.put(category, 0);
            }
        }

        int total = result.values().stream().mapToInt(Integer::intValue).sum();
        log.info("전체 크롤링 완료: {}개", total);

        return result;
    }

    /**
     * 특정 분야 크롤링
     */
    public int crawlCategory(String category) {
        String categoryCode = CATEGORY_CODES.get(category);
        if (categoryCode == null) {
            log.error("잘못된 카테고리: {}", category);
            return 0;
        }

        List<News> newsList = new ArrayList<>();
        String url = baseUrl + "/" + categoryCode;

        try {
            log.info("{} 크롤링 시작: {}", category, url);

            Document doc = Jsoup.connect(url)
                    .userAgent(userAgent)
                    .timeout(10000)
                    .get();

            // 뉴스 목록 파싱
            Elements newsElements = doc.select("div.sa_text");

            int count = 0;
            for (Element newsElement : newsElements) {
                if (count >= articlesPerCategory) break;

                try {
                    News news = parseNewsElement(newsElement, category);
                    if (news != null) {
                        newsList.add(news);
                        count++;
                    }

                    // 요청 간 딜레이
                    Thread.sleep(delayMs);

                } catch (Exception e) {
                    log.error("기사 파싱 실패", e);
                }
            }

            // DB 저장
            int saved = saveNewsList(newsList);
            log.info("{} 저장 완료: {}개", category, saved);

            return saved;

        } catch (Exception e) {
            log.error("{} 크롤링 실패: {}", category, e.getMessage());
            return 0;
        }
    }

    /**
     * 뉴스 Element 파싱
     */
    private News parseNewsElement(Element newsElement, String category) {
        try {
            // 제목과 링크
            Element titleElement = newsElement.selectFirst("a.sa_text_title");
            if (titleElement == null) return null;

            String title = titleElement.text();
            String articleUrl = titleElement.attr("abs:href");

            // 언론사
            Element sourceElement = newsElement.selectFirst("div.sa_text_press");
            String source = sourceElement != null ? sourceElement.text() : "알 수 없음";

            // 기사 상세 페이지에서 본문 가져오기
            String content = fetchArticleContent(articleUrl);

            if (content == null || content.isEmpty()) {
                return null;
            }

            // News 객체 생성
            return News.builder()
                    .title(title)
                    .content(content)
                    .url(articleUrl)
                    .category(category)
                    .source(source)
                    .publishedAt(LocalDateTime.now())
                    .build();

        } catch (Exception e) {
            log.error("뉴스 파싱 실패", e);
            return null;
        }
    }

    /**
     * 기사 상세 페이지에서 본문 추출
     */
    private String fetchArticleContent(String articleUrl) {
        int retry = 0;

        while (retry < maxRetry) {
            try {
                Document doc = Jsoup.connect(articleUrl)
                        .userAgent(userAgent)
                        .timeout(10000)
                        .get();

                // 네이버 뉴스 본문 선택자
                Element contentElement = doc.selectFirst("article#dic_area");

                if (contentElement != null) {
                    // 광고, 스크립트 등 제거
                    contentElement.select("script, style, .ad, .advertisement").remove();
                    return contentElement.text();
                }

                return null;

            } catch (Exception e) {
                retry++;
                log.warn("본문 가져오기 실패 (재시도 {}/{}): {}", retry, maxRetry, articleUrl);

                if (retry < maxRetry) {
                    try {
                        Thread.sleep(21000);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                    }
                }
            }
        }

        return null;
    }

    /**
     * 뉴스 목록 저장 (중복 제외)
     */
    private int saveNewsList(List<News> newsList) {
        int saved = 0;

        for (News news : newsList) {
            try {
                News savedNews = newsService.saveNews(news);
                if (savedNews != null) {
                    saved++;
                    log.debug("뉴스 저장: {}", news.getTitle());
                }
            } catch (Exception e) {
                log.error("뉴스 저장 실패: {}", news.getTitle(), e);
            }
        }

        return saved;
    }
}