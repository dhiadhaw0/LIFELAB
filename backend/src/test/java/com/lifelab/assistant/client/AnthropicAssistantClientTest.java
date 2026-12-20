package com.lifelab.assistant.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.lifelab.config.AssistantProperties;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class AnthropicAssistantClientTest {

    final AssistantProperties props = new AssistantProperties(true, "Anthropic", "https://api.example.test", "secret-key", "some-model", 4000, 321,
            Duration.ofSeconds(5), 20);
    MockRestServiceServer server;
    AnthropicAssistantClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(props.baseUrl());
        server = MockRestServiceServer.bindTo(builder).build();
        client = new AnthropicAssistantClient(props, builder.build());
    }

    @Test
    void itSendsTheMessagesRequestAndReturnsTheJoinedText() {
        server.expect(requestTo("https://api.example.test/v1/messages"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-api-key", "secret-key"))
                .andExpect(header("anthropic-version", "2023-06-01"))
                .andExpect(jsonPath("$.model").value("some-model"))
                .andExpect(jsonPath("$.max_tokens").value(321))
                .andExpect(jsonPath("$.system").value("be kind"))
                .andExpect(jsonPath("$.messages[0].role").value("user"))
                .andExpect(jsonPath("$.messages[0].content").value("the material"))
                .andRespond(withSuccess("""
                        {"content":[{"type":"text","text":"First. "},{"type":"tool_use","id":"x"},{"type":"text","text":"Second."}]}""",
                        MediaType.APPLICATION_JSON));
        assertThat(client.complete("be kind", "the material")).isEqualTo("First. Second.");
        server.verify();
    }

    @Test
    void aRefusalOrAnOutageBecomesAGenericProviderErrorWithoutTheBody() {
        server.expect(requestTo("https://api.example.test/v1/messages")).andRespond(withStatus(HttpStatus.UNAUTHORIZED)
                .body("{\"error\":\"invalid key secret-key, you sent: the material\"}").contentType(MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> client.complete("s", "the material")).isInstanceOf(AssistantProviderException.class)
                .hasMessageContaining("401").hasMessageNotContaining("secret-key").hasMessageNotContaining("the material");

        server.reset();
        server.expect(requestTo("https://api.example.test/v1/messages")).andRespond(withServerError());
        assertThatThrownBy(() -> client.complete("s", "m")).isInstanceOf(AssistantProviderException.class).hasMessageContaining("500");
    }

    @Test
    void anAnswerWithoutTextIsAnError() {
        server.expect(requestTo("https://api.example.test/v1/messages"))
                .andRespond(withSuccess("{\"content\":[]}", MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> client.complete("s", "m")).isInstanceOf(AssistantProviderException.class);

        server.reset();
        server.expect(requestTo("https://api.example.test/v1/messages"))
                .andRespond(withSuccess("{\"content\":[{\"type\":\"text\",\"text\":\"   \"}]}", MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> client.complete("s", "m")).isInstanceOf(AssistantProviderException.class);
    }
}
