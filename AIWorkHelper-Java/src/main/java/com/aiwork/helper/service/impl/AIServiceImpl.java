package com.aiwork.helper.service.impl;

import com.aiwork.helper.config.DashScopeProperties;
import com.aiwork.helper.repository.ChatLogRepository;
import com.aiwork.helper.service.AIService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class AIServiceImpl implements AIService {

    private final DashScopeProperties dashScopeProperties;
    private final ChatLogRepository chatLogRepository;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate = new RestTemplate();

    // In-memory fallback history. Redis would be better for production.
    private final Map<String, ArrayNode> conversationHistory = new ConcurrentHashMap<>();

    @Override
    public String chat(String userId, String message, String conversationId) {
        try {
            log.info("AI chat request: userId={}, conversationId={}", userId, conversationId);

            ArrayNode messages = getOrCreateHistory(conversationId);

            ObjectNode userMessage = objectMapper.createObjectNode();
            userMessage.put("role", "user");
            userMessage.put("content", message);
            messages.add(userMessage);

            ObjectNode requestBody = objectMapper.createObjectNode();
            requestBody.put("model", dashScopeProperties.getChat().getModel());
            requestBody.set("messages", messages);
            requestBody.put("temperature", dashScopeProperties.getChat().getTemperature());

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(dashScopeProperties.getApiKey());

            HttpEntity<String> request = new HttpEntity<>(
                    objectMapper.writeValueAsString(requestBody),
                    headers
            );

            String url = dashScopeProperties.getBaseUrl() + "/chat/completions";
            ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);

            JsonNode responseJson = objectMapper.readTree(response.getBody());
            String aiResponse = responseJson.path("choices")
                    .path(0)
                    .path("message")
                    .path("content")
                    .asText();

            ObjectNode assistantMessage = objectMapper.createObjectNode();
            assistantMessage.put("role", "assistant");
            assistantMessage.put("content", aiResponse);
            messages.add(assistantMessage);

            if (messages.size() > 20) {
                ArrayNode trimmedMessages = objectMapper.createArrayNode();
                for (int i = messages.size() - 20; i < messages.size(); i++) {
                    trimmedMessages.add(messages.get(i));
                }
                conversationHistory.put(conversationId, trimmedMessages);
            }

            log.info("AI chat response generated: conversationId={}, responseLength={}",
                    conversationId, aiResponse.length());
            return aiResponse;
        } catch (Exception e) {
            log.error("AI chat failed: userId={}, conversationId={}", userId, conversationId, e);
            return "抱歉，AI服务暂时不可用，请稍后再试。";
        }
    }

    @Override
    public void clearHistory(String conversationId) {
        conversationHistory.remove(conversationId);
        log.info("Conversation history cleared: conversationId={}", conversationId);
    }

    @Override
    public void addMessageToHistory(String conversationId, String role, String content) {
        if (conversationId == null || conversationId.isEmpty()) {
            log.warn("Skip adding message because conversationId is empty");
            return;
        }

        ArrayNode messages = getOrCreateHistory(conversationId);
        ObjectNode message = objectMapper.createObjectNode();
        message.put("role", role);
        message.put("content", content);
        messages.add(message);

        log.debug("Added message to conversation history: conversationId={}, role={}",
                conversationId, role);
    }

    private ArrayNode getOrCreateHistory(String conversationId) {
        if (conversationId == null || conversationId.isEmpty()) {
            return objectMapper.createArrayNode();
        }

        return conversationHistory.computeIfAbsent(conversationId, ignored -> {
            ArrayNode history = objectMapper.createArrayNode();

            try {
                PageRequest pageRequest = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "sendTime"));
                var chatLogs = chatLogRepository.findByConversationId(conversationId, pageRequest).getContent();

                for (int i = chatLogs.size() - 1; i >= 0; i--) {
                    var chatLog = chatLogs.get(i);
                    ObjectNode message = objectMapper.createObjectNode();
                    message.put("role", "user");
                    message.put("content", chatLog.getMsgContent());
                    history.add(message);
                }

                log.debug("Loaded {} chat history records from database", chatLogs.size());
            } catch (Exception e) {
                log.warn("Failed to load conversation history: conversationId={}", conversationId, e);
            }

            return history;
        });
    }
}
