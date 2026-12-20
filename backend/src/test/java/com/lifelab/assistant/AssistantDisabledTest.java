package com.lifelab.assistant;

import static com.lifelab.support.AuthTestSupport.uniqueEmail;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lifelab.config.AssistantProperties;
import com.lifelab.support.AbstractIntegrationTest;
import com.lifelab.support.AuthTestSupport;
import com.lifelab.support.AuthTestSupport.Session;
import com.lifelab.support.CapturingEmailService;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Out of the box (no setting at all) the assistant is off, and asking it does nothing and reaches nobody. */
class AssistantDisabledTest extends AbstractIntegrationTest {

    @Autowired
    CapturingEmailService emails;

    final ObjectMapper json = new ObjectMapper();
    AuthTestSupport api;
    Session ada;

    @BeforeEach
    void setUp() throws Exception {
        api = new AuthTestSupport(mockMvc);
        ada = api.signUp(emails, uniqueEmail(), "Ada Lovelace");
    }

    @Test
    void itIsOffByDefaultAndSaysSo() throws Exception {
        JsonNode s = json.readTree(api.get("/api/v1/assistant/status", ada.access()).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(s.get("available").asBoolean()).isFalse();
        assertThat(s.get("usedToday").asInt()).isZero();
    }

    @Test
    void askingItIsAnOrdinaryUnavailableAndUsesNothing() throws Exception {
        var body = Map.of("task", "EXPAND_IDEA", "text", "An idea", "consent", true);
        String problem = api.post("/api/v1/assistant/suggestions", body, ada.access()).andExpect(status().isServiceUnavailable())
                .andReturn().getResponse().getContentAsString();
        assertThat(json.readTree(problem).get("code").asText()).isEqualTo("ASSISTANT_UNAVAILABLE");
    }

    @Test
    void aSwitchWithoutAKeyIsStillOff() {
        assertThat(new AssistantProperties(true, "X", "https://x", "", "m", 100, 100, Duration.ofSeconds(1), 1).available()).isFalse();
        assertThat(new AssistantProperties(true, "X", "https://x", null, "m", 100, 100, Duration.ofSeconds(1), 1).available()).isFalse();
        assertThat(new AssistantProperties(false, "X", "https://x", "key", "m", 100, 100, Duration.ofSeconds(1), 1).available()).isFalse();
        assertThat(new AssistantProperties(true, "X", "https://x", "key", "m", 100, 100, Duration.ofSeconds(1), 1).available()).isTrue();
    }
}
