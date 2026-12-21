package com.unilink.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.unilink.common.ApiResponse;
import com.unilink.common.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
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
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/ai")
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

    public record ActivityDescriptionRequest(
            String title,
            String type,
            String location,
            String startTime,
            String endTime,
            String participationMode,
            Integer maxParticipants,
            Integer teamMinSize,
            Integer teamMaxSize,
            String description) {
    }

    public record ActivityDescriptionResult(String description) {
    }

    @PostMapping("/activity-description")
    @PreAuthorize("hasAnyRole('ORGANIZER','ADMIN')")
    public ApiResponse<ActivityDescriptionResult> generateActivityDescription(
            @RequestBody ActivityDescriptionRequest request) {
        if (request == null || isBlank(request.title()) || isBlank(request.type())) {
            throw new BusinessException("请先填写活动名称和活动类型");
        }
        if (!aiEnabled || isBlank(apiKey)) {
            throw new BusinessException("AI 服务未配置，请设置 AI_API_KEY 后重启后端");
        }

        try {
            String description = callLlm(buildPrompt(request)).trim();
            if (description.isBlank()) {
                throw new IllegalStateException("AI 服务返回了空内容");
            }
            return ApiResponse.ok(new ActivityDescriptionResult(description));
        } catch (Exception e) {
            log.warn("活动简介生成失败：{}", e.getMessage());
            throw new BusinessException("AI 生成暂不可用，请检查服务配置后重试");
        }
    }

    private String buildPrompt(ActivityDescriptionRequest request) {
        StringBuilder details = new StringBuilder()
                .append("活动名称：").append(request.title()).append('\n')
                .append("活动类型：").append(request.type()).append('\n');
        append(details, "地点", request.location());
        append(details, "开始时间", request.startTime());
        append(details, "结束时间", request.endTime());
        append(details, "参与方式", participationModeLabel(request.participationMode()));
        append(details, "人数上限", request.maxParticipants());
        append(details, "团队人数要求", request.teamMinSize() == null && request.teamMaxSize() == null
                ? null : (request.teamMinSize() == null ? "未填写" : request.teamMinSize())
                + " ~ " + (request.teamMaxSize() == null ? "未填写" : request.teamMaxSize()));

        String task = isBlank(request.description())
                ? "请为这个校园活动撰写一段简洁、吸引人的中文活动简介。"
                : "请润色下面的活动简介，让表达更清晰、吸引人，同时保留原意。\n现有简介：" + request.description();

        return """
                你是校园活动文案助手。请根据活动信息撰写或润色活动简介。
                只输出简介正文，不要标题、解释或 Markdown。
                不要编造活动信息；未提供的地点、时间、奖项、嘉宾等内容不要自行补充。
                简介控制在 80 至 180 个中文字符。

                %s
                %s
                """.formatted(details, task);
    }

    private void append(StringBuilder details, String label, Object value) {
        if (value != null && !value.toString().isBlank()) {
            details.append(label).append('：').append(value).append('\n');
        }
    }

    private String callLlm(String prompt) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "model", model,
                "temperature", 0.7,
                "messages", List.of(
                        Map.of("role", "system", "content", "你负责撰写准确、简洁的校园活动中文文案。"),
                        Map.of("role", "user", "content", prompt))));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(apiUrl))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build()
                .send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() / 100 != 2) {
            throw new IllegalStateException("AI 服务返回 HTTP " + response.statusCode());
        }
        JsonNode content = objectMapper.readTree(response.body())
                .path("choices").path(0).path("message").path("content");
        return content.asText();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String participationModeLabel(String mode) {
        if (mode == null) return null;
        return switch (mode) {
            case "INDIVIDUAL" -> "个人参与";
            case "TEAM" -> "团队参与";
            case "EITHER" -> "个人或团队均可参与";
            default -> mode;
        };
    }
}
