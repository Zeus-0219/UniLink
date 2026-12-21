package com.unilink.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.unilink.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

/**
 * 可选的 AI 需求解析：把自然语言招募需求转换为结构化条件。
 *
 * 说明（与需求书 3.5 一致）：
 * - 大模型仅用于需求解析，候选人筛选 / 人数限制 / 权限校验仍由后端规则逻辑完成；
 * - app.ai.enabled=false 或调用失败时自动降级，前端仍可直接填写结构化条件走规则匹配。
 */
@Slf4j
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${app.ai.enabled:false}")
    private boolean aiEnabled;

    @Value("${app.ai.api-url:}")
    private String apiUrl;

    @Value("${app.ai.api-key:}")
    private String apiKey;

    @Value("${app.ai.model:gpt-4o-mini}")
    private String model;

    public record ParseRequest(String text) {
    }

    public record ParseResult(boolean enabled,
                               List<String> skills,
                               String role,
                               String interests,
                               String times,
                               Integer headcount,
                               String message) {
    }

    @PostMapping("/parse")
    public ApiResponse<ParseResult> parse(@RequestBody ParseRequest req) {
        if (req.text() == null || req.text().isBlank()) {
            return ApiResponse.ok(fallback("请输入需要解析的招募需求描述"));
        }
        if (!aiEnabled || apiKey == null || apiKey.isBlank()) {
            return ApiResponse.ok(fallback("AI 服务未启用，已降级为规则匹配：请在表单中直接填写结构化招募条件"));
        }
        try {
            String content = callLlm(req.text());
            String json = extractJson(content);
            JsonNode node = objectMapper.readTree(json);
            return ApiResponse.ok(new ParseResult(
                    true,
                    toList(node.path("skills")),
                    text(node, "role"),
                    text(node, "interests"),
                    text(node, "times"),
                    node.hasNonNull("headcount") ? node.get("headcount").asInt() : null,
                    "AI 解析成功，已填充结构化条件，可修改后提交"));
        } catch (Exception e) {
            log.warn("AI 解析失败，降级为规则匹配：{}", e.getMessage());
            return ApiResponse.ok(fallback("AI 解析暂不可用，已降级为规则匹配：请直接填写结构化招募条件"));
        }
    }

    /** 调用 OpenAI 兼容接口 */
    private String callLlm(String text) throws Exception {
        String systemPrompt = """
                你是校园团队招募助手。请把用户的自然语言招募需求解析为 JSON：
                {"skills": ["技能1","技能2"], "role": "目标角色", "interests": "兴趣1,兴趣2", "times": "时间1,时间2", "headcount": 1}
                没有的字段返回空值。只输出 JSON，不要任何解释。
                """;
        String body = objectMapper.writeValueAsString(java.util.Map.of(
                "model", model,
                "temperature", 0,
                "messages", List.of(
                        java.util.Map.of("role", "system", "content", systemPrompt),
                        java.util.Map.of("role", "user", "content", text))));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(apiUrl))
                .timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build()
                .send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() / 100 != 2) {
            throw new IllegalStateException("AI 服务返回 " + response.statusCode());
        }
        return objectMapper.readTree(response.body())
                .path("choices").path(0).path("message").path("content").asText();
    }

    /** 从模型输出中提取 JSON（兼容 ```json ... ``` 围栏） */
    private String extractJson(String content) {
        String s = content.trim();
        if (s.startsWith("```")) {
            int start = s.indexOf('{');
            int end = s.lastIndexOf('}');
            if (start >= 0 && end > start) {
                return s.substring(start, end + 1);
            }
        }
        return s;
    }

    private List<String> toList(JsonNode node) {
        if (!node.isArray()) {
            return List.of();
        }
        List<String> list = new java.util.ArrayList<>();
        node.forEach(n -> {
            if (!n.isNull() && !n.asText().isBlank()) {
                list.add(n.asText());
            }
        });
        return list;
    }

    private String text(JsonNode node, String field) {
        JsonNode v = node.get(field);
        if (v == null || v.isNull()) return null;
        return v.asText();
    }

    private ParseResult fallback(String message) {
        return new ParseResult(false, List.of(), null, null, null, null, message);
    }
}
