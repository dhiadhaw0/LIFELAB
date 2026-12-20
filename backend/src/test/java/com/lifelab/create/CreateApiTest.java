package com.lifelab.create;

import static com.lifelab.support.AuthTestSupport.PASSWORD;
import static com.lifelab.support.AuthTestSupport.uniqueEmail;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lifelab.support.AbstractIntegrationTest;
import com.lifelab.support.AuthTestSupport;
import com.lifelab.support.AuthTestSupport.Session;
import com.lifelab.support.CapturingEmailService;
import com.lifelab.support.TestImages;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;

class CreateApiTest extends AbstractIntegrationTest {

    @Autowired
    CapturingEmailService emails;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    Clock clock;

    final ObjectMapper json = new ObjectMapper();
    AuthTestSupport api;
    Session ada;
    Session bob;

    @BeforeEach
    void setUp() throws Exception {
        api = new AuthTestSupport(mockMvc);
        ada = api.signUp(emails, uniqueEmail(), "Ada Lovelace");
        bob = api.signUp(emails, uniqueEmail(), "Bob Builder");
    }

    // ---------- helpers ----------

    static Map<String, Object> body(Object... kv) {
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    JsonNode parse(String s) throws Exception {
        return json.readTree(s);
    }

    JsonNode project(Session s, Object... kv) throws Exception {
        Map<String, Object> b = body("title", "A Project");
        b.putAll(body(kv));
        return parse(api.post("/api/v1/projects", b, s.access()).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
    }

    /** A full replacement built from the project as last returned, with some fields changed. */
    JsonNode updateProject(Session s, JsonNode p, Object... kv) throws Exception {
        Map<String, Object> b = body("title", p.get("title").asText(), "version", p.get("version").asLong());
        for (String f : List.of("description", "category", "status", "difficulty", "startDate", "targetDate", "completedOn",
                "estimatedBudget", "budgetCurrency", "notes", "finalResult")) {
            if (p.has(f)) {
                b.put(f, p.get(f).isNumber() ? p.get(f).decimalValue() : p.get(f).asText());
            }
        }
        b.putAll(body(kv));
        return parse(api.json(HttpMethod.PUT, url(p), b, s.access()).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }

    String url(JsonNode p) {
        return "/api/v1/projects/" + p.get("id").asText();
    }

    JsonNode getProject(Session s, JsonNode p) throws Exception {
        return getJson(s, url(p));
    }

    JsonNode getJson(Session s, String path) throws Exception {
        return parse(api.get(path, s.access()).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    JsonNode step(Session s, JsonNode p, String title, Object... kv) throws Exception {
        Map<String, Object> b = body("title", title);
        b.putAll(body(kv));
        return parse(api.post(url(p) + "/steps", b, s.access()).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
    }

    void tick(Session s, JsonNode p, JsonNode step, boolean done) throws Exception {
        api.json(HttpMethod.PUT, url(p) + "/steps/" + step.get("id").asText(),
                body("title", step.get("title").asText(), "done", done), s.access()).andExpect(status().isOk());
    }

    JsonNode setStatus(Session s, JsonNode p, String status) throws Exception {
        return parse(api.json(HttpMethod.PUT, url(p) + "/status", body("status", status), s.access())
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    String upload(Session s, String purpose) throws Exception {
        var file = new MockMultipartFile("file", "c.png", "image/png", TestImages.png(200, 300));
        return parse(api.upload(HttpMethod.POST, "/api/v1/files", file, Map.of("purpose", purpose), s.access())
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asText();
    }

    JsonNode addImage(Session s, JsonNode p, Object... kv) throws Exception {
        Map<String, Object> b = body("fileId", upload(s, "PROJECT_IMAGE"));
        b.putAll(body(kv));
        return parse(api.post(url(p) + "/images", b, s.access()).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
    }

    boolean fileRowExists(String id) {
        return jdbc.queryForObject("select count(*) from stored_files where id = ?::uuid", Integer.class, id) > 0;
    }

    String today() {
        return LocalDate.now(clock).toString();
    }

    // ---------- create & validate ----------

    @Test
    void aProjectStartsPlannedWithSensibleDefaults() throws Exception {
        JsonNode p = project(ada, "title", "  Oak shelf  ", "category", " Woodworking ", "description", "A wall shelf");
        assertThat(p.get("title").asText()).isEqualTo("Oak shelf");
        assertThat(p.get("category").asText()).isEqualTo("Woodworking");
        assertThat(p.get("status").asText()).isEqualTo("PLANNED");
        assertThat(p.get("progressPercent").asInt()).isZero();
        assertThat(p.get("budgetCurrency").asText()).isEqualTo("EUR");
        assertThat(p.get("materialsCost").decimalValue()).isEqualByComparingTo("0");
        assertThat(p.get("steps")).isEmpty();
        assertThat(p.get("materials")).isEmpty();
        assertThat(p.get("images")).isEmpty();
        assertThat(p.has("startDate")).isFalse();
        assertThat(p.has("completedOn")).isFalse();
        assertThat(getProject(ada, p).get("title").asText()).isEqualTo("Oak shelf");
    }

    @Test
    void invalidInputIsRefusedWithAHelpfulError() throws Exception {
        api.post("/api/v1/projects", body("title", "   "), ada.access())
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        api.post("/api/v1/projects", body("title", "T", "budgetCurrency", "EURO"), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/projects", body("title", "T", "estimatedBudget", -1), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/projects", body("title", "T", "progressPercent", 101), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/projects", body("title", "T", "difficulty", "IMPOSSIBLE"), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/projects", body("title", "T", "startDate", "2026-05-10", "targetDate", "2026-05-01"), ada.access())
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("BUSINESS_RULE_VIOLATION"));
        api.post("/api/v1/projects", body("title", "x".repeat(201)), ada.access()).andExpect(status().isBadRequest());
    }

    @Test
    void budgetAndCurrencyAreStoredExactly() throws Exception {
        JsonNode p = project(ada, "estimatedBudget", 149.9, "budgetCurrency", "usd", "difficulty", "ADVANCED");
        assertThat(p.get("estimatedBudget").decimalValue()).isEqualByComparingTo("149.90");
        assertThat(p.get("budgetCurrency").asText()).isEqualTo("USD");
        assertThat(p.get("difficulty").asText()).isEqualTo("ADVANCED");
    }

    @Test
    void creatingDirectlyInProgressStartsTodayAndKeepsAHandSetPercentage() throws Exception {
        JsonNode p = project(ada, "status", "IN_PROGRESS", "progressPercent", 40);
        assertThat(p.get("status").asText()).isEqualTo("IN_PROGRESS");
        assertThat(p.get("startDate").asText()).isEqualTo(today());
        assertThat(p.get("progressPercent").asInt()).isEqualTo(40);
    }

    // ---------- status, progress and steps ----------

    @Test
    void stepsDriveProgressAndStartTheProject() throws Exception {
        JsonNode p = project(ada);
        JsonNode s1 = step(ada, p, "Cut");
        JsonNode s2 = step(ada, p, "Sand");
        step(ada, p, "Oil");
        step(ada, p, "Hang");
        assertThat(getProject(ada, p).get("progressPercent").asInt()).isZero();
        assertThat(getProject(ada, p).get("status").asText()).isEqualTo("PLANNED");

        tick(ada, p, s1, true);
        JsonNode started = getProject(ada, p);
        assertThat(started.get("progressPercent").asInt()).isEqualTo(25);
        assertThat(started.get("status").asText()).isEqualTo("IN_PROGRESS");
        assertThat(started.get("startDate").asText()).isEqualTo(today());
        assertThat(started.get("steps").get(0).get("done").asBoolean()).isTrue();
        assertThat(started.get("steps").get(0).has("doneAt")).isTrue();

        tick(ada, p, s2, true);
        assertThat(getProject(ada, p).get("progressPercent").asInt()).isEqualTo(50);
        tick(ada, p, s2, false);
        JsonNode back = getProject(ada, p);
        assertThat(back.get("progressPercent").asInt()).isEqualTo(25);
        assertThat(back.get("steps").get(1).has("doneAt")).isFalse();
    }

    @Test
    void finishingTheLastStepDoesNotCompleteTheProjectOnItsOwn() throws Exception {
        JsonNode p = project(ada);
        JsonNode s = step(ada, p, "Only step");
        tick(ada, p, s, true);
        JsonNode after = getProject(ada, p);
        assertThat(after.get("progressPercent").asInt()).isEqualTo(100);
        assertThat(after.get("status").asText()).isEqualTo("IN_PROGRESS"); // the maker decides when it is truly finished
    }

    @Test
    void completingTicksEveryStepAndAStepAddedLaterReopensTheProject() throws Exception {
        JsonNode p = project(ada);
        step(ada, p, "One");
        step(ada, p, "Two");
        JsonNode done = setStatus(ada, p, "COMPLETED");
        assertThat(done.get("status").asText()).isEqualTo("COMPLETED");
        assertThat(done.get("progressPercent").asInt()).isEqualTo(100);
        assertThat(done.get("completedOn").asText()).isEqualTo(today());
        assertThat(done.get("steps").findValues("done")).allMatch(JsonNode::asBoolean);

        step(ada, p, "Afterthought");
        JsonNode reopened = getProject(ada, p);
        assertThat(reopened.get("status").asText()).isEqualTo("IN_PROGRESS");
        assertThat(reopened.get("progressPercent").asInt()).isEqualTo(67);
        assertThat(reopened.has("completedOn")).isFalse();
    }

    @Test
    void reopeningACompletedProjectKeepsItsStepsAndClearsTheCompletionDate() throws Exception {
        JsonNode p = project(ada);
        step(ada, p, "One");
        setStatus(ada, p, "COMPLETED");
        JsonNode reopened = setStatus(ada, p, "IN_PROGRESS");
        assertThat(reopened.get("status").asText()).isEqualTo("IN_PROGRESS");
        assertThat(reopened.get("progressPercent").asInt()).isEqualTo(100);
        assertThat(reopened.has("completedOn")).isFalse();
    }

    @Test
    void aProjectWithFinishedStepsCannotGoBackToPlanned() throws Exception {
        JsonNode p = project(ada);
        JsonNode s = step(ada, p, "One");
        tick(ada, p, s, true);
        api.json(HttpMethod.PUT, url(p) + "/status", body("status", "PLANNED"), ada.access())
                .andExpect(status().isUnprocessableEntity());
        tick(ada, p, s, false);
        assertThat(setStatus(ada, p, "PLANNED").get("progressPercent").asInt()).isZero();
    }

    @Test
    void aHandSetPercentageIsHonouredOnlyWhenNothingElseDecidesIt() throws Exception {
        JsonNode planned = project(ada);
        assertThat(updateProject(ada, planned, "progressPercent", 30).get("progressPercent").asInt()).isZero(); // planned is 0%

        JsonNode running = updateProject(ada, planned, "status", "IN_PROGRESS", "progressPercent", 30);
        assertThat(running.get("progressPercent").asInt()).isEqualTo(30);
        running = updateProject(ada, running, "progressPercent", 55);
        assertThat(running.get("progressPercent").asInt()).isEqualTo(55);

        JsonNode withSteps = project(ada, "status", "IN_PROGRESS");
        step(ada, withSteps, "A");
        step(ada, withSteps, "B");
        JsonNode current = getProject(ada, withSteps);
        assertThat(updateProject(ada, current, "progressPercent", 90).get("progressPercent").asInt()).isZero(); // follows the steps

        JsonNode done = updateProject(ada, running, "status", "COMPLETED", "progressPercent", 10);
        assertThat(done.get("progressPercent").asInt()).isEqualTo(100);
    }

    @Test
    void completionDatesAreChecked() throws Exception {
        JsonNode p = project(ada, "startDate", "2026-03-01");
        JsonNode done = updateProject(ada, p, "status", "COMPLETED", "completedOn", "2026-03-15");
        assertThat(done.get("completedOn").asText()).isEqualTo("2026-03-15");

        JsonNode other = project(ada, "startDate", "2026-03-01");
        api.json(HttpMethod.PUT, url(other), body("title", "T", "version", other.get("version").asLong(), "startDate", "2026-03-01",
                "status", "COMPLETED", "completedOn", "2026-02-01"), ada.access()).andExpect(status().isUnprocessableEntity());
        api.json(HttpMethod.PUT, url(other), body("title", "T", "version", other.get("version").asLong(),
                "status", "COMPLETED", "completedOn", LocalDate.now(clock).plusDays(2).toString()), ada.access())
                .andExpect(status().isUnprocessableEntity());
        assertThat(getProject(ada, other).get("status").asText()).isEqualTo("PLANNED"); // nothing was half-applied
    }

    @Test
    void startingAProjectPlannedForTheFutureMovesItsStartToToday() throws Exception {
        String later = LocalDate.now(clock).plusDays(10).toString();
        JsonNode p = project(ada, "startDate", later, "targetDate", LocalDate.now(clock).plusDays(30).toString());
        JsonNode started = setStatus(ada, p, "IN_PROGRESS");
        assertThat(started.get("startDate").asText()).isEqualTo(today());
    }

    @Test
    void pausingKeepsEverything() throws Exception {
        JsonNode p = project(ada);
        JsonNode s = step(ada, p, "One");
        step(ada, p, "Two");
        tick(ada, p, s, true);
        JsonNode paused = setStatus(ada, p, "PAUSED");
        assertThat(paused.get("status").asText()).isEqualTo("PAUSED");
        assertThat(paused.get("progressPercent").asInt()).isEqualTo(50);
        assertThat(paused.get("startDate").asText()).isEqualTo(today());
    }

    // ---------- updating ----------

    @Test
    void anUpdateReplacesTheEditableFieldsAndClearsWhatIsAbsent() throws Exception {
        JsonNode p = project(ada, "description", "d", "category", "c", "notes", "n", "finalResult", "f", "difficulty", "BEGINNER",
                "estimatedBudget", 50, "startDate", "2026-01-01", "targetDate", "2026-02-01");
        JsonNode cleared = parse(api.json(HttpMethod.PUT, url(p), body("title", "Renamed", "version", p.get("version").asLong()),
                ada.access()).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(cleared.get("title").asText()).isEqualTo("Renamed");
        for (String f : List.of("description", "category", "notes", "finalResult", "difficulty", "estimatedBudget", "startDate", "targetDate")) {
            assertThat(cleared.has(f)).as(f).isFalse();
        }
        assertThat(cleared.get("status").asText()).isEqualTo("PLANNED"); // absent status means unchanged
        assertThat(cleared.get("version").asLong()).isGreaterThan(p.get("version").asLong());
    }

    @Test
    void aStaleOrMissingVersionIsRefused() throws Exception {
        JsonNode p = project(ada);
        updateProject(ada, p, "title", "First edit");
        api.json(HttpMethod.PUT, url(p), body("title", "Second", "version", p.get("version").asLong()), ada.access())
                .andExpect(status().isConflict());
        api.json(HttpMethod.PUT, url(p), body("title", "Second"), ada.access())
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void theDatabaseItselfRefusesInconsistentProjects() throws Exception {
        JsonNode p = project(ada);
        String id = p.get("id").asText();
        assertThatThrownBy(() -> jdbc.update("update projects set progress_percent = 5 where id = ?::uuid", id))
                .isInstanceOf(DataIntegrityViolationException.class); // planned but progress
        assertThatThrownBy(() -> jdbc.update("update projects set status = 'COMPLETED' where id = ?::uuid", id))
                .isInstanceOf(DataIntegrityViolationException.class); // completed without 100% and a date
        assertThatThrownBy(() -> jdbc.update("update projects set completed_on = current_date where id = ?::uuid", id))
                .isInstanceOf(DataIntegrityViolationException.class); // a completion date on an unfinished project
        assertThatThrownBy(() -> jdbc.update("update projects set start_date = '2026-05-02', target_date = '2026-05-01' where id = ?::uuid", id))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("update projects set estimated_budget = -1 where id = ?::uuid", id))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("update projects set budget_currency = 'eur' where id = ?::uuid", id))
                .isInstanceOf(DataIntegrityViolationException.class);
        JsonNode s = step(ada, p, "One");
        assertThatThrownBy(() -> jdbc.update("update project_steps set done = true where id = ?::uuid", s.get("id").asText()))
                .isInstanceOf(DataIntegrityViolationException.class); // done without a time
    }

    // ---------- ownership ----------

    @Test
    void nobodyElseCanSeeChangeOrDeleteMyProjects() throws Exception {
        JsonNode p = project(ada, "title", "Private work");
        JsonNode s = step(ada, p, "A step");
        JsonNode m = parse(api.post(url(p) + "/materials", body("kind", "MATERIAL", "name", "Oak"), ada.access())
                .andReturn().getResponse().getContentAsString());
        JsonNode img = addImage(ada, p);

        api.get(url(p), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.PUT, url(p), body("title", "Hijacked", "version", p.get("version").asLong()), bob.access())
                .andExpect(status().isNotFound());
        api.json(HttpMethod.PUT, url(p) + "/status", body("status", "COMPLETED"), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.DELETE, url(p), null, bob.access()).andExpect(status().isNotFound());
        api.post(url(p) + "/steps", body("title", "Intruder"), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.PUT, url(p) + "/steps/" + s.get("id").asText(), body("title", "x", "done", true), bob.access())
                .andExpect(status().isNotFound());
        api.json(HttpMethod.DELETE, url(p) + "/steps/" + s.get("id").asText(), null, bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.PUT, url(p) + "/steps/order", body("stepIds", List.of(s.get("id").asText())), bob.access())
                .andExpect(status().isNotFound());
        api.post(url(p) + "/materials", body("kind", "TOOL", "name", "Saw"), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.DELETE, url(p) + "/materials/" + m.get("id").asText(), null, bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.PUT, url(p) + "/images/" + img.get("id").asText(), body("caption", "mine now"), bob.access())
                .andExpect(status().isNotFound());
        api.json(HttpMethod.DELETE, url(p) + "/images/" + img.get("id").asText(), null, bob.access()).andExpect(status().isNotFound());
        api.post(url(p) + "/images", body("fileId", upload(bob, "PROJECT_IMAGE")), bob.access()).andExpect(status().isNotFound());

        assertThat(list(bob, "").get("totalItems").asInt()).isZero();
        assertThat(getJson(bob, "/api/v1/projects/gallery").get("totalItems").asInt()).isZero();
        assertThat(getProject(ada, p).get("title").asText()).isEqualTo("Private work");
        assertThat(getProject(ada, p).get("steps")).hasSize(1);
    }

    @Test
    void childrenCannotBeReachedThroughAnotherProject() throws Exception {
        JsonNode first = project(ada, "title", "First");
        JsonNode second = project(ada, "title", "Second");
        JsonNode s = step(ada, first, "Belongs to first");
        api.json(HttpMethod.PUT, url(second) + "/steps/" + s.get("id").asText(), body("title", "x"), ada.access())
                .andExpect(status().isNotFound());
        api.json(HttpMethod.DELETE, url(second) + "/steps/" + s.get("id").asText(), null, ada.access()).andExpect(status().isNotFound());
        api.post(url(second) + "/images", body("fileId", upload(ada, "PROJECT_IMAGE"), "stepId", s.get("id").asText()), ada.access())
                .andExpect(status().isNotFound());
    }

    // ---------- listing ----------

    JsonNode list(Session s, String query) throws Exception {
        return getJson(s, "/api/v1/projects" + query);
    }

    @Test
    void listingFiltersSortsAndPages() throws Exception {
        JsonNode shelf = project(ada, "title", "Oak shelf", "category", "Woodworking", "difficulty", "BEGINNER", "description", "wall mounted");
        JsonNode vase = project(ada, "title", "Blue vase", "category", "Ceramics", "difficulty", "ADVANCED", "status", "IN_PROGRESS");
        project(ada, "title", "100% cotton cushion", "category", "Handmade");
        project(bob, "title", "Bob's oak table", "category", "Woodworking");

        assertThat(list(ada, "").get("totalItems").asInt()).isEqualTo(3);
        assertThat(list(ada, "?status=IN_PROGRESS").get("items")).hasSize(1);
        assertThat(list(ada, "?category=woodworking").get("items").get(0).get("id").asText()).isEqualTo(shelf.get("id").asText());
        assertThat(list(ada, "?difficulty=ADVANCED").get("items").get(0).get("id").asText()).isEqualTo(vase.get("id").asText());
        assertThat(list(ada, "?q=OAK").get("items")).hasSize(1); // case-insensitive, and never Bob's
        assertThat(list(ada, "?q=wall").get("items")).hasSize(1); // also searches the description
        assertThat(list(ada, "?q=%").get("items")).hasSize(1); // a literal percent sign, not a wildcard
        assertThat(list(ada, "?q=zzz").get("items")).isEmpty();

        JsonNode byTitle = list(ada, "?sort=title&dir=asc");
        assertThat(byTitle.get("items").get(0).get("title").asText()).isEqualTo("100% cotton cushion");
        assertThat(byTitle.get("items").get(2).get("title").asText()).isEqualTo("Oak shelf");

        JsonNode firstPage = list(ada, "?size=2&sort=created&dir=asc");
        assertThat(firstPage.get("items")).hasSize(2);
        assertThat(firstPage.get("totalItems").asInt()).isEqualTo(3);
        assertThat(firstPage.get("totalPages").asInt()).isEqualTo(2);
        assertThat(list(ada, "?size=2&page=1&sort=created&dir=asc").get("items")).hasSize(1);

        api.get("/api/v1/projects?sort=password", ada.access()).andExpect(status().isBadRequest());
        api.get("/api/v1/projects?status=NOPE", ada.access()).andExpect(status().isBadRequest());
    }

    @Test
    void theListShowsHowManyStepsAreDone() throws Exception {
        JsonNode p = project(ada);
        JsonNode s = step(ada, p, "A");
        step(ada, p, "B");
        step(ada, p, "C");
        tick(ada, p, s, true);
        JsonNode item = list(ada, "").get("items").get(0);
        assertThat(item.get("stepCount").asInt()).isEqualTo(3);
        assertThat(item.get("stepsDone").asInt()).isEqualTo(1);
        assertThat(item.get("progressPercent").asInt()).isEqualTo(33);
        assertThat(item.has("notes")).isFalse(); // summaries stay light
    }

    // ---------- steps ----------

    @Test
    void stepsKeepTheirOrderAndCanBeReordered() throws Exception {
        JsonNode p = project(ada);
        JsonNode a = step(ada, p, "A", "description", "first");
        JsonNode b = step(ada, p, "B");
        JsonNode c = step(ada, p, "C");
        assertThat(a.get("position").asInt()).isLessThan(b.get("position").asInt());

        String order = "/steps/order";
        JsonNode reordered = parse(api.json(HttpMethod.PUT, url(p) + order,
                body("stepIds", List.of(c.get("id").asText(), a.get("id").asText(), b.get("id").asText())), ada.access())
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(reordered.findValuesAsText("title")).containsExactly("C", "A", "B");
        assertThat(getProject(ada, p).get("steps").findValuesAsText("title")).containsExactly("C", "A", "B");

        api.json(HttpMethod.PUT, url(p) + order, body("stepIds", List.of(a.get("id").asText())), ada.access())
                .andExpect(status().isBadRequest()); // must list every step
        api.json(HttpMethod.PUT, url(p) + order, body("stepIds", List.of(a.get("id").asText(), b.get("id").asText(),
                UUID.randomUUID().toString())), ada.access()).andExpect(status().isBadRequest());

        JsonNode next = step(ada, p, "D");
        assertThat(next.get("position").asInt()).isGreaterThan(2);
        assertThat(getProject(ada, p).get("steps").get(3).get("title").asText()).isEqualTo("D");
    }

    @Test
    void editingAStepKeepsItsDoneStateUnlessAskedToChangeIt() throws Exception {
        JsonNode p = project(ada);
        JsonNode s = step(ada, p, "Draft", "done", true);
        api.json(HttpMethod.PUT, url(p) + "/steps/" + s.get("id").asText(), body("title", "Final title", "description", "  more  "), ada.access())
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Final title"))
                .andExpect(jsonPath("$.description").value("more")).andExpect(jsonPath("$.done").value(true));
        api.post(url(p) + "/steps", body("title", " "), ada.access()).andExpect(status().isBadRequest());
    }

    @Test
    void removingAStepRecomputesProgressAndKeepsItsPhotos() throws Exception {
        JsonNode p = project(ada);
        JsonNode a = step(ada, p, "A");
        JsonNode b = step(ada, p, "B");
        tick(ada, p, a, true);
        JsonNode photo = addImage(ada, p, "stepId", b.get("id").asText(), "caption", "Glue-up");
        assertThat(photo.get("stepId").asText()).isEqualTo(b.get("id").asText());

        api.json(HttpMethod.DELETE, url(p) + "/steps/" + b.get("id").asText(), null, ada.access()).andExpect(status().isNoContent());
        JsonNode after = getProject(ada, p);
        assertThat(after.get("progressPercent").asInt()).isEqualTo(100);
        assertThat(after.get("images")).hasSize(1);
        assertThat(after.get("images").get(0).has("stepId")).isFalse();
        assertThat(after.get("images").get(0).get("caption").asText()).isEqualTo("Glue-up");
    }

    @Test
    void aProjectHasAtMostOneHundredSteps() throws Exception {
        JsonNode p = project(ada);
        for (int i = 0; i < 100; i++) {
            jdbc.update("insert into project_steps (id, project_id, owner_id, position, title) "
                    + "select gen_random_uuid(), id, owner_id, ?, 'S' from projects where id = ?::uuid", i, p.get("id").asText());
        }
        api.post(url(p) + "/steps", body("title", "One too many"), ada.access())
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("BUSINESS_RULE_VIOLATION"));
    }

    // ---------- materials and tools ----------

    @Test
    void materialsAndToolsAreTrackedWithTheirCost() throws Exception {
        JsonNode p = project(ada, "estimatedBudget", 100);
        JsonNode oak = parse(api.post(url(p) + "/materials", body("kind", "MATERIAL", "name", " Oak board ", "quantity", "2 m", "cost", 24.5),
                ada.access()).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        api.post(url(p) + "/materials", body("kind", "MATERIAL", "name", "Oil", "cost", 9.99, "acquired", true), ada.access())
                .andExpect(status().isCreated());
        api.post(url(p) + "/materials", body("kind", "TOOL", "name", "Hand saw"), ada.access())
                .andExpect(status().isCreated()).andExpect(jsonPath("$.cost").doesNotExist()).andExpect(jsonPath("$.acquired").value(false));

        assertThat(oak.get("name").asText()).isEqualTo("Oak board");
        JsonNode detail = getProject(ada, p);
        assertThat(detail.get("materials")).hasSize(3);
        assertThat(detail.get("materialsCost").decimalValue()).isEqualByComparingTo("34.49");

        api.json(HttpMethod.PUT, url(p) + "/materials/" + oak.get("id").asText(),
                body("kind", "MATERIAL", "name", "Oak board", "quantity", "3 m", "cost", 30, "acquired", true), ada.access())
                .andExpect(status().isOk()).andExpect(jsonPath("$.quantity").value("3 m")).andExpect(jsonPath("$.acquired").value(true));
        assertThat(getProject(ada, p).get("materialsCost").decimalValue()).isEqualByComparingTo("39.99");

        api.json(HttpMethod.DELETE, url(p) + "/materials/" + oak.get("id").asText(), null, ada.access()).andExpect(status().isNoContent());
        assertThat(getProject(ada, p).get("materials")).hasSize(2);

        api.post(url(p) + "/materials", body("kind", "WIDGET", "name", "x"), ada.access()).andExpect(status().isBadRequest());
        api.post(url(p) + "/materials", body("kind", "TOOL", "name", " "), ada.access()).andExpect(status().isBadRequest());
        api.post(url(p) + "/materials", body("kind", "TOOL", "name", "x", "cost", -2), ada.access()).andExpect(status().isBadRequest());
    }

    // ---------- photos ----------

    @Test
    void photosJoinTheGalleryWithACaptionAndAStep() throws Exception {
        JsonNode p = project(ada, "title", "Vase");
        JsonNode s = step(ada, p, "Glazing");
        JsonNode photo = addImage(ada, p, "caption", "  First coat ", "stepId", s.get("id").asText());
        assertThat(photo.get("caption").asText()).isEqualTo("First coat");
        assertThat(photo.get("finalPhoto").asBoolean()).isFalse();
        assertThat(photo.get("url").asText()).startsWith("/api/v1/files/");
        api.get(photo.get("url").asText(), ada.access()).andExpect(status().isOk());
        api.get(photo.get("url").asText(), bob.access()).andExpect(status().isNotFound()); // files are private

        JsonNode updated = parse(api.json(HttpMethod.PUT, url(p) + "/images/" + photo.get("id").asText(),
                body("finalPhoto", true), ada.access()).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(updated.get("finalPhoto").asBoolean()).isTrue();
        assertThat(updated.has("caption")).isFalse(); // a full replacement: absent caption and step are cleared
        assertThat(updated.has("stepId")).isFalse();
        assertThat(getProject(ada, p).get("images")).hasSize(1);
    }

    @Test
    void aPhotoMustBeMyOwnUnusedProjectImage() throws Exception {
        JsonNode p = project(ada);
        String mine = upload(ada, "PROJECT_IMAGE");
        api.post(url(p) + "/images", body("fileId", upload(bob, "PROJECT_IMAGE")), ada.access()).andExpect(status().isNotFound());
        api.post(url(p) + "/images", body("fileId", upload(ada, "POST_COVER")), ada.access()).andExpect(status().isBadRequest());
        api.post(url(p) + "/images", body("fileId", upload(ada, "PROJECT_COVER")), ada.access()).andExpect(status().isBadRequest());
        api.post(url(p) + "/images", body("fileId", UUID.randomUUID().toString()), ada.access()).andExpect(status().isNotFound());
        api.post(url(p) + "/images", body(), ada.access()).andExpect(status().isBadRequest());
        api.post(url(p) + "/images", body("fileId", mine), ada.access()).andExpect(status().isCreated());
        api.post(url(p) + "/images", body("fileId", mine), ada.access()).andExpect(status().isConflict());
        api.post(url(p) + "/images", body("fileId", upload(ada, "PROJECT_IMAGE"), "stepId", UUID.randomUUID().toString()), ada.access())
                .andExpect(status().isNotFound());
    }

    @Test
    void deletingAPhotoDeletesItsFile() throws Exception {
        JsonNode p = project(ada);
        JsonNode photo = addImage(ada, p);
        String fileId = photo.get("url").asText().substring(photo.get("url").asText().lastIndexOf('/') + 1);
        assertThat(fileRowExists(fileId)).isTrue();
        api.json(HttpMethod.DELETE, url(p) + "/images/" + photo.get("id").asText(), null, ada.access()).andExpect(status().isNoContent());
        assertThat(fileRowExists(fileId)).isFalse();
        assertThat(getProject(ada, p).get("images")).isEmpty();
    }

    @Test
    void theGalleryGathersEveryPhotoNewestFirst() throws Exception {
        JsonNode shelf = project(ada, "title", "Shelf");
        JsonNode vase = project(ada, "title", "Vase");
        JsonNode first = addImage(ada, shelf, "caption", "one");
        addImage(ada, vase, "caption", "two", "finalPhoto", true);
        JsonNode third = addImage(ada, shelf, "caption", "three");
        addImage(bob, project(bob), "caption", "bob's");

        JsonNode all = getJson(ada, "/api/v1/projects/gallery");
        assertThat(all.get("totalItems").asInt()).isEqualTo(3);
        assertThat(all.get("items").get(0).get("id").asText()).isEqualTo(third.get("id").asText());
        assertThat(all.get("items").get(0).get("projectTitle").asText()).isEqualTo("Shelf");
        assertThat(all.get("items").get(2).get("id").asText()).isEqualTo(first.get("id").asText());

        JsonNode finals = getJson(ada, "/api/v1/projects/gallery?finalOnly=true");
        assertThat(finals.get("items")).hasSize(1);
        assertThat(finals.get("items").get(0).get("projectTitle").asText()).isEqualTo("Vase");

        JsonNode oneProject = getJson(ada, "/api/v1/projects/gallery?projectId=" + shelf.get("id").asText());
        assertThat(oneProject.get("items")).hasSize(2);
        assertThat(getJson(ada, "/api/v1/projects/gallery?projectId=" + vase.get("id").asText() + "&finalOnly=true").get("items")).hasSize(1);
        assertThat(getJson(ada, "/api/v1/projects/gallery?projectId=" + UUID.randomUUID()).get("items")).isEmpty();

        JsonNode paged = getJson(ada, "/api/v1/projects/gallery?size=2&page=1");
        assertThat(paged.get("items")).hasSize(1);
        assertThat(paged.get("last").asBoolean()).isTrue();
    }

    // ---------- covers ----------

    @Test
    void aCoverMustBeMyOwnUnusedProjectCoverAndIsCleanedUp() throws Exception {
        String first = upload(ada, "PROJECT_COVER");
        JsonNode p = project(ada, "coverFileId", first);
        assertThat(p.get("coverUrl").asText()).endsWith(first);

        api.post("/api/v1/projects", body("title", "T", "coverFileId", upload(bob, "PROJECT_COVER")), ada.access())
                .andExpect(status().isNotFound());
        api.post("/api/v1/projects", body("title", "T", "coverFileId", upload(ada, "PROJECT_IMAGE")), ada.access())
                .andExpect(status().isBadRequest());
        api.post("/api/v1/projects", body("title", "T", "coverFileId", first), ada.access()).andExpect(status().isConflict());

        String second = upload(ada, "PROJECT_COVER");
        JsonNode swapped = updateProject(ada, p, "coverFileId", second);
        assertThat(fileRowExists(first)).isFalse();
        JsonNode removed = updateProject(ada, swapped);
        assertThat(removed.has("coverUrl")).isFalse();
        assertThat(fileRowExists(second)).isFalse();
    }

    // ---------- deleting ----------

    @Test
    void deletingAProjectRemovesItsContentAndFiles() throws Exception {
        String cover = upload(ada, "PROJECT_COVER");
        JsonNode p = project(ada, "coverFileId", cover);
        step(ada, p, "A");
        api.post(url(p) + "/materials", body("kind", "TOOL", "name", "Saw"), ada.access());
        JsonNode photo = addImage(ada, p);
        String photoFile = photo.get("url").asText().substring(photo.get("url").asText().lastIndexOf('/') + 1);
        JsonNode survivor = project(ada, "title", "Survivor");
        String id = p.get("id").asText();

        api.json(HttpMethod.DELETE, url(p), null, ada.access()).andExpect(status().isNoContent());

        api.get(url(p), ada.access()).andExpect(status().isNotFound());
        for (String t : List.of("project_steps", "project_materials", "project_images")) {
            assertThat(jdbc.queryForObject("select count(*) from " + t + " where project_id = ?::uuid", Integer.class, id))
                    .as(t).isZero();
        }
        assertThat(fileRowExists(cover)).isFalse();
        assertThat(fileRowExists(photoFile)).isFalse();
        getProject(ada, survivor);
    }

    // ---------- dashboard ----------

    @Test
    void theDashboardSummarisesMyProjects() throws Exception {
        JsonNode running = project(ada, "title", "Running", "category", "Woodworking", "status", "IN_PROGRESS");
        step(ada, running, "A");
        project(ada, "title", "Planned one", "category", "Woodworking");
        JsonNode done = project(ada, "title", "Done", "category", "Painting");
        setStatus(ada, done, "COMPLETED");
        JsonNode old = project(ada, "title", "Old", "startDate", "2025-01-01");
        updateProject(ada, old, "status", "COMPLETED", "completedOn", "2025-02-01");
        project(ada, "title", "Paused", "status", "PAUSED");
        addImage(ada, running);
        project(bob, "title", "Not mine", "status", "IN_PROGRESS");

        JsonNode stats = getJson(ada, "/api/v1/projects/stats");
        assertThat(stats.get("total").asInt()).isEqualTo(5);
        assertThat(stats.get("planned").asInt()).isEqualTo(1);
        assertThat(stats.get("inProgress").asInt()).isEqualTo(1);
        assertThat(stats.get("paused").asInt()).isEqualTo(1);
        assertThat(stats.get("completed").asInt()).isEqualTo(2);
        assertThat(stats.get("completedThisYear").asInt()).isEqualTo(1);
        assertThat(stats.get("photos").asInt()).isEqualTo(1);
        assertThat(stats.get("active")).hasSize(1);
        assertThat(stats.get("active").get(0).get("title").asText()).isEqualTo("Running");
        assertThat(stats.get("active").get(0).get("stepCount").asInt()).isEqualTo(1);

        JsonNode months = stats.get("completedPerMonth");
        assertThat(months).hasSize(12);
        assertThat(months.get(11).get("month").asText()).isEqualTo(YearMonth.now(clock).toString());
        assertThat(months.get(11).get("count").asInt()).isEqualTo(1);

        JsonNode categories = getJson(ada, "/api/v1/projects/categories");
        assertThat(categories.get(0).get("category").asText()).isEqualTo("Woodworking");
        assertThat(categories.get(0).get("count").asInt()).isEqualTo(2);
        assertThat(categories).hasSize(2);

        JsonNode empty = getJson(api.signUp(emails, uniqueEmail(), "New Maker"), "/api/v1/projects/stats");
        assertThat(empty.get("total").asInt()).isZero();
        assertThat(empty.get("active")).isEmpty();
    }

    // ---------- account deletion ----------

    @Test
    void deletingTheAccountRemovesEveryProject() throws Exception {
        String email = uniqueEmail();
        Session doomed = api.signUp(emails, email, "Doomed Maker");
        UUID userId = jdbc.queryForObject("select id from users where email = ?", UUID.class, email);
        String cover = upload(doomed, "PROJECT_COVER");
        JsonNode p = project(doomed, "coverFileId", cover);
        step(doomed, p, "A");
        api.post(url(p) + "/materials", body("kind", "TOOL", "name", "Saw"), doomed.access());
        JsonNode photo = addImage(doomed, p);
        String photoFile = photo.get("url").asText().substring(photo.get("url").asText().lastIndexOf('/') + 1);
        JsonNode survivor = project(ada, "title", "Survivor");

        api.json(HttpMethod.DELETE, "/api/v1/users/me", Map.of("password", PASSWORD), doomed.access())
                .andExpect(status().isNoContent());

        for (String t : List.of("projects", "project_steps", "project_materials", "project_images")) {
            assertThat(jdbc.queryForObject("select count(*) from " + t + " where owner_id = ?", Integer.class, userId))
                    .as(t).isZero();
        }
        assertThat(fileRowExists(cover)).isFalse();
        assertThat(fileRowExists(photoFile)).isFalse();
        getProject(ada, survivor);
    }
}
