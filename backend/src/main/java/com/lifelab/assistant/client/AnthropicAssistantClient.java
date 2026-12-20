package com.lifelab.assistant.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.lifelab.config.AssistantProperties;
import java.net.http.HttpClient;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/** Talks to the Anthropic Messages API. Never logs the request or the reply: only the HTTP status of a failure. */
@Slf4j
@Component
public class AnthropicAssistantClient implements AssistantClient {

    private static final String VERSION = "2023-06-01";

    private final AssistantProperties props;
    private final RestClient http;

    @Autowired
    public AnthropicAssistantClient(AssistantProperties props) {
        this.props = props;
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(props.timeout()).build());
        factory.setReadTimeout(props.timeout());
        this.http = RestClient.builder().baseUrl(props.baseUrl()).requestFactory(factory).build();
    }

    /** For tests that bring their own RestClient (a mock server). */
    AnthropicAssistantClient(AssistantProperties props, RestClient http) {
        this.props = props;
        this.http = http;
    }

    @Override
    public String complete(String system, String userMessage) {
        Map<String, Object> body = Map.of(
                "model", props.model(),
                "max_tokens", props.maxOutputTokens(),
                "system", system,
                "messages", List.of(Map.of("role", "user", "content", userMessage)));
        JsonNode reply;
        try {
            reply = http.post().uri("/v1/messages")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("x-api-key", props.apiKey())
                    .header("anthropic-version", VERSION)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientResponseException e) {
            log.warn("Assistant provider answered HTTP {}", e.getStatusCode().value());
            throw new AssistantProviderException("The provider refused the request (HTTP " + e.getStatusCode().value() + ")");
        } catch (RestClientException e) {
            log.warn("Assistant provider unreachable: {}", e.getClass().getSimpleName());
            throw new AssistantProviderException("The provider could not be reached", e);
        }
        StringBuilder text = new StringBuilder();
        if (reply != null && reply.path("content").isArray()) {
            for (JsonNode block : reply.get("content")) {
                if ("text".equals(block.path("type").asText()) && block.hasNonNull("text")) {
                    text.append(block.get("text").asText());
                }
            }
        }
        String answer = text.toString().strip();
        if (answer.isEmpty()) {
            throw new AssistantProviderException("The provider sent no text");
        }
        return answer;
    }
}
