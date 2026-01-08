package org.example.newstalk.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.newstalk.entity.News;
import org.example.newstalk.entity.QuestionAnswer;
import org.example.newstalk.repository.NewsRepository;
import org.example.newstalk.repository.QuestionAnswerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 질문-답변 비즈니스 로직 Service (원문 기반)
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QuestionService {

    private final QuestionAnswerRepository questionAnswerRepository;
    private final NewsRepository newsRepository;
    private final OpenAIService openAIService;

    /**
     * 질문에 대한 답변 가져오기 (캐싱 적용)
     */
    @Transactional
    public String getAnswer(Long newsId, String originalQuestion) {
        // 1. 뉴스 조회
        News news = newsRepository.findById(newsId)
                .orElseThrow(() -> new IllegalArgumentException("뉴스를 찾을 수 없습니다: " + newsId));

        // 2. 질문 정규화
        String normalizedQuestion = normalizeQuestion(originalQuestion);

        // 3. 캐시 확인
        Optional<QuestionAnswer> cached = findValidCache(newsId, normalizedQuestion);

        if (cached.isPresent()) {
            log.info("캐시 히트! 뉴스ID: {}, 질문: {}", newsId, normalizedQuestion);
            return cached.get().getAnswer();
        }

        // 4. 캐시 미스 - 새로 생성 (원문 기반)
        log.info("캐시 미스! AI 답변 생성 중... 뉴스ID: {}, 질문: {}", newsId, normalizedQuestion);
        String answer = openAIService.generateAnswer(originalQuestion, news.getTitle(), news.getContent());

        // 5. 캐시 저장
        saveAnswer(news, normalizedQuestion, answer, false);

        return answer;
    }

    /**
     * 질문 정규화
     */
    private String normalizeQuestion(String originalQuestion) {
        return openAIService.normalizeQuestion(originalQuestion);
    }

    /**
     * 유효한 캐시 조회
     */
    private Optional<QuestionAnswer> findValidCache(Long newsId, String normalizedQuestion) {
        return questionAnswerRepository.findValidCache(newsId, normalizedQuestion, LocalDateTime.now());
    }

    /**
     * 답변 저장
     */
    @Transactional
    public QuestionAnswer saveAnswer(News news, String normalizedQuestion, String answer, boolean isFaq) {
        QuestionAnswer qa = QuestionAnswer.builder()
                .news(news)
                .normalizedQuestion(normalizedQuestion)
                .answer(answer)
                .isFaq(isFaq)
                .build();

        return questionAnswerRepository.save(qa);
    }

    /**
     * FAQ 5개 자동 생성 (원문 기반)
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void generateFAQ(Long newsId) {
        try {
            News news = newsRepository.findById(newsId)
                    .orElseThrow(() -> new IllegalArgumentException("뉴스를 찾을 수 없습니다: " + newsId));

            // 이미 FAQ가 있으면 스킵
            long faqCount = questionAnswerRepository.countByNewsIdAndIsFaqTrue(newsId);
            if (faqCount >= 5) {
                log.debug("이미 FAQ 존재: {}", news.getTitle());
                return;
            }

            // OpenAI로 FAQ 생성 (원문 기반!)
            String faqText = openAIService.generateFAQ(news.getTitle(), news.getContent());

            // FAQ 파싱 및 저장
            parseFAQAndSave(news, faqText);

            log.info("FAQ 생성 완료: {} (5개)", news.getTitle());

        } catch (Exception e) {
            log.error("FAQ 생성 중 예외 발생 (newsId: {}): {}", newsId, e.getMessage());
        }
    }

    /**
     * 모든 뉴스에 대해 FAQ 자동 생성
     */
    @Transactional(readOnly = false)
    public int autoGenerateFaqsForAllNews() {
        List<News> allNews = newsRepository.findAll();
        int successCount = 0;
        int failCount = 0;

        log.info("FAQ 생성 대상 뉴스: {}개", allNews.size());

        for (int i = 0; i < allNews.size(); i++) {
            News news = allNews.get(i);

            try {
                // 이미 FAQ가 있는지 확인
                long existingFaqCount = questionAnswerRepository.countByNewsIdAndIsFaqTrue(news.getId());

                if (existingFaqCount >= 5) {
                    log.debug("FAQ 이미 존재, 건너뛰기: {}", news.getTitle());
                    continue;
                }

                // FAQ 생성 (별도 트랜잭션)
                generateFAQ(news.getId());
                successCount++;

                // 진행 상황 로그 (10개마다)
                if ((i + 1) % 10 == 0) {
                    log.info("FAQ 진행 중: {}/{} 완료 (성공: {}, 실패: {})",
                            i + 1, allNews.size(), successCount, failCount);
                }

                // API 부하 방지
                if (i < allNews.size() - 1) {
                    Thread.sleep(100);
                }

            } catch (Exception e) {
                failCount++;
                log.error("FAQ 생성 실패 ({}/{}): {} - {}",
                        i + 1, allNews.size(), news.getTitle(), e.getMessage());
            }
        }

        log.info("✅ FAQ 생성 완료: 성공 {}개, 실패 {}개", successCount, failCount);
        return successCount;
    }

    /**
     * FAQ 텍스트 파싱 및 저장
     */
    private void parseFAQAndSave(News news, String faqText) {
        String[] lines = faqText.split("\n");

        String currentQuestion = null;
        StringBuilder currentAnswer = new StringBuilder();

        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) continue;

            if (line.startsWith("Q") && line.contains(":")) {
                // 이전 Q&A 저장
                if (currentQuestion != null && currentAnswer.length() > 0) {
                    try {
                        String normalized = normalizeQuestion(currentQuestion);
                        saveAnswer(news, normalized, currentAnswer.toString().trim(), true);
                    } catch (Exception e) {
                        log.error("FAQ 저장 실패: {} - {}", currentQuestion, e.getMessage());
                    }
                }

                // 새 질문 시작
                currentQuestion = line.substring(line.indexOf(":") + 1).trim();
                currentAnswer = new StringBuilder();

            } else if (line.startsWith("A") && line.contains(":")) {
                // 답변 시작
                currentAnswer.append(line.substring(line.indexOf(":") + 1).trim());
            } else {
                // 답변 이어짐
                if (currentAnswer.length() > 0) {
                    currentAnswer.append(" ").append(line);
                }
            }
        }

        // 마지막 Q&A 저장
        if (currentQuestion != null && currentAnswer.length() > 0) {
            try {
                String normalized = normalizeQuestion(currentQuestion);
                saveAnswer(news, normalized, currentAnswer.toString().trim(), true);
            } catch (Exception e) {
                log.error("FAQ 저장 실패 (마지막): {} - {}", currentQuestion, e.getMessage());
            }
        }
    }

    /**
     * 특정 뉴스의 FAQ 조회
     */
    public List<QuestionAnswer> findFAQByNewsId(Long newsId) {
        return questionAnswerRepository.findByNewsIdAndIsFaqTrue(newsId);
    }

    /**
     * 특정 뉴스의 모든 질문-답변 조회
     */
    public List<QuestionAnswer> findAllByNewsId(Long newsId) {
        return questionAnswerRepository.findByNewsIdOrderByCreatedAtDesc(newsId);
    }

    /**
     * 만료된 캐시 삭제
     */
    @Transactional
    public int deleteExpiredCache() {
        int deleted = questionAnswerRepository.deleteExpiredCache(LocalDateTime.now());
        log.info("만료된 캐시 삭제: {}개", deleted);
        return deleted;
    }

    /**
     * 캐시 히트율 계산
     */
    public double calculateCacheHitRate() {
        long totalQuestions = questionAnswerRepository.count();
        long faqCount = questionAnswerRepository.countByIsFaqTrue();

        if (totalQuestions == 0) return 0.0;

        return (double) faqCount / totalQuestions * 100;
    }

    /**
     * 뉴스 관련성 검증
     */
    public boolean isQuestionRelatedToNews(String question, Long newsId) {
        News news = newsRepository.findById(newsId)
                .orElseThrow(() -> new IllegalArgumentException("뉴스를 찾을 수 없습니다: " + newsId));

        return openAIService.isNewsRelated(question, news.getTitle());
    }
}