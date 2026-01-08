package org.example.newstalk.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * OpenAI API 호출 Service (요약 제거 버전)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OpenAIService {

    @Value("${openai.api.key}")
    private String apiKey;

    @Value("${openai.api.base-url}")
    private String apiUrl;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 질문 정규화
     */
    public String normalizeQuestion(String question) {
        String prompt = String.format(
                "다음 질문을 간단한 키워드 형태로 정규화해주세요. 답변은 정규화된 질문만 출력하세요.\n\n" +
                        "질문: %s\n\n" +
                        "정규화된 질문:",
                question
        );

        return callOpenAI(prompt, "gpt-4o-mini", 50);
    }

    /**
     * 뉴스 기반 답변 생성
     */
    public String generateAnswer(String question, String newsTitle, String newsContent) {
        String prompt = String.format(
                "다음 뉴스 기사를 읽고 질문에 답변해주세요.\n\n" +
                        "제목: %s\n\n" +
                        "내용:\n%s\n\n" +
                        "질문: %s\n\n" +
                        "답변: 뉴스 내용을 바탕으로 명확하고 간결하게 답변해주세요.",
                newsTitle,
                newsContent,
                question
        );

        return callOpenAI(prompt, "gpt-4o", 300);
    }

    /**
     * FAQ 5개 자동 생성 (원문 기반)
     */
    public String generateFAQ(String newsTitle, String newsContent) {
        String prompt = String.format(
                "다음 뉴스 기사를 읽고 독자들이 궁금해할 만한 질문 5개와 그에 대한 답변을 생성해주세요.\n\n" +
                        "제목: %s\n\n" +
                        "내용:\n%s\n\n" +
                        "형식:\n" +
                        "Q1: [질문1]\n" +
                        "A1: [답변1]\n\n" +
                        "Q2: [질문2]\n" +
                        "A2: [답변2]\n\n" +
                        "(Q3~Q5도 동일한 형식으로)\n\n" +
                        "주의사항:\n" +
                        "- 질문은 구체적이고 명확하게\n" +
                        "- 답변은 기사 내용을 바탕으로 간결하게 (2-3문장)\n" +
                        "- 누가, 무엇을, 왜, 언제, 어디서 등 5W1H 활용\n" +
                        "- 독자가 가장 궁금해할 핵심 내용 위주로",
                newsTitle,
                newsContent
        );

        return callOpenAI(prompt, "gpt-4o", 800);
    }

    /**
     * 뉴스 관련성 검증
     */
    public boolean isNewsRelated(String question, String newsTitle) {
        String prompt = String.format(
                "다음 질문이 아래 뉴스 제목과 관련이 있는지 판단해주세요.\n\n" +
                        "뉴스 제목: %s\n\n" +
                        "질문: %s\n\n" +
                        "관련이 있으면 'YES', 없으면 'NO'로만 답변해주세요.",
                newsTitle,
                question
        );

        String response = callOpenAI(prompt, "gpt-4o-mini", 10);
        return response.trim().equalsIgnoreCase("YES");
    }

    /**
     * OpenAI API 호출 (공통 메서드)
     */
    private String callOpenAI(String prompt, String model, int maxTokens) {
        try {
            // 요청 헤더
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            // 요청 본문
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", model);
            requestBody.put("messages", List.of(
                    Map.of("role", "user", "content", prompt)
            ));
            requestBody.put("max_tokens", maxTokens);
            requestBody.put("temperature", 0.7);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            // API 호출
            ResponseEntity<String> response = restTemplate.exchange(
                    apiUrl,
                    HttpMethod.POST,
                    entity,
                    String.class
            );

            // 응답 파싱
            JsonNode root = objectMapper.readTree(response.getBody());
            String content = root.path("choices").get(0)
                    .path("message").path("content").asText();

            return content.trim();

        } catch (Exception e) {
            log.error("OpenAI API 호출 실패: {}", e.getMessage());
            throw new RuntimeException("AI 답변 생성 실패", e);
        }
    }
}