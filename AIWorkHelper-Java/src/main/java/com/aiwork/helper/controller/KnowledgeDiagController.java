package com.aiwork.helper.controller;

import com.aiwork.helper.ai.knowledge.VectorStoreService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/knowledge/diag")
@RequiredArgsConstructor
public class KnowledgeDiagController {

    private final VectorStoreService vectorStoreService;

    @GetMapping("/status")
    public Map<String, Object> getStatus() {
        Map<String, Object> result = new HashMap<>();
        try {
            result.put("size", vectorStoreService.size());
            result.put("status", "ok");
        } catch (Exception e) {
            result.put("status", "error");
            result.put("error", e.getMessage());
            log.error("Failed to fetch knowledge base status", e);
        }
        return result;
    }

    @GetMapping("/search")
    public Map<String, Object> testSearch(@RequestParam String query) {
        Map<String, Object> result = new HashMap<>();
        result.put("query", query);

        try {
            long startTime = System.currentTimeMillis();
            int size = vectorStoreService.size();
            result.put("vectorStoreSize", size);

            if (size == 0) {
                result.put("status", "empty");
                result.put("message", "向量库为空");
                return result;
            }

            List<VectorStoreService.StoredDocument> docs = vectorStoreService.searchSimilar(query, 3);

            result.put("searchTimeMs", System.currentTimeMillis() - startTime);
            result.put("resultCount", docs.size());

            if (docs.isEmpty()) {
                result.put("status", "no_results");
                result.put("message", "未找到相关结果");
            } else {
                result.put("status", "ok");
                List<Map<String, Object>> docSummaries = docs.stream().map(doc -> {
                    Map<String, Object> summary = new HashMap<>();
                    summary.put("id", doc.getId());
                    summary.put("source", doc.getSource());
                    summary.put("chunkIndex", doc.getChunkIndex());
                    summary.put("contentPreview", doc.getContent() != null
                            ? doc.getContent().substring(0, Math.min(200, doc.getContent().length()))
                            : null);
                    return summary;
                }).toList();
                result.put("documents", docSummaries);
            }
        } catch (Exception e) {
            result.put("status", "error");
            result.put("error", e.getClass().getName() + ": " + e.getMessage());
            log.error("Knowledge search diagnostic failed", e);
        }

        return result;
    }

    @PostMapping("/clear")
    public Map<String, Object> clear() {
        Map<String, Object> result = new HashMap<>();
        try {
            int sizeBefore = vectorStoreService.size();
            vectorStoreService.clear();
            int sizeAfter = vectorStoreService.size();

            result.put("status", "ok");
            result.put("sizeBefore", sizeBefore);
            result.put("sizeAfter", sizeAfter);
        } catch (Exception e) {
            result.put("status", "error");
            result.put("error", e.getMessage());
            log.error("Failed to clear knowledge base", e);
        }
        return result;
    }
}
