package com.lifelab.explore;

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

class ExploreApiTest extends AbstractIntegrationTest {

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

    JsonNode experience(Session s, Object... kv) throws Exception {
        Map<String, Object> b = body("title", "An Experience");
        b.putAll(body(kv));
        return parse(api.post("/api/v1/experiences", b, s.access()).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
    }

    /** A full replacement built from the experience as last returned, with some fields changed. */
    JsonNode updateExperience(Session s, JsonNode e, Object... kv) throws Exception {
        Map<String, Object> b = body("title", e.get("title").asText(), "version", e.get("version").asLong());
        for (String f : List.of("kind", "status", "description", "tips", "location", "category", "startDate", "endDate", "visibility")) {
            if (e.has(f)) {
                b.put(f, e.get(f).asText());
            }
        }
        for (String f : List.of("latitude", "longitude")) {
            if (e.has(f)) {
                b.put(f, e.get(f).decimalValue());
            }
        }
        if (e.has("rating")) {
            b.put("rating", e.get("rating").asInt());
        }
        b.put("favorite", e.get("favorite").asBoolean());
        b.putAll(body(kv));
        return parse(api.json(HttpMethod.PUT, url(e), b, s.access()).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }

    String url(JsonNode e) {
        return "/api/v1/experiences/" + e.get("id").asText();
    }

    JsonNode getExperience(Session s, JsonNode e) throws Exception {
        return getJson(s, url(e));
    }

    JsonNode getJson(Session s, String path) throws Exception {
        return parse(api.get(path, s.access()).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    JsonNode list(Session s, String query) throws Exception {
        return getJson(s, "/api/v1/experiences" + query);
    }

    JsonNode setStatus(Session s, JsonNode e, String status) throws Exception {
        return parse(api.json(HttpMethod.PUT, url(e) + "/status", body("status", status), s.access())
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    JsonNode setVisibility(Session s, JsonNode e, String visibility) throws Exception {
        return parse(api.json(HttpMethod.PUT, url(e) + "/visibility", body("visibility", visibility), s.access())
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    String upload(Session s, String purpose) throws Exception {
        var file = new MockMultipartFile("file", "p.png", "image/png", TestImages.png(200, 300));
        return parse(api.upload(HttpMethod.POST, "/api/v1/files", file, Map.of("purpose", purpose), s.access())
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asText();
    }

    JsonNode addPhoto(Session s, JsonNode e, Object... kv) throws Exception {
        Map<String, Object> b = body("fileId", upload(s, "EXPERIENCE_IMAGE"));
        b.putAll(body(kv));
        return parse(api.post(url(e) + "/images", b, s.access()).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
    }

    static String fileId(JsonNode photo) {
        String url = photo.get("url").asText();
        return url.substring(url.lastIndexOf('/') + 1);
    }

    boolean fileRowExists(String id) {
        return jdbc.queryForObject("select count(*) from stored_files where id = ?::uuid", Integer.class, id) > 0;
    }

    String today() {
        return LocalDate.now(clock).toString();
    }

    String daysFromToday(int days) {
        return LocalDate.now(clock).plusDays(days).toString();
    }

    // ---------- create & validate ----------

    @Test
    void anExperienceStartsOnTheWishlistAndPrivate() throws Exception {
        JsonNode e = experience(ada, "title", "  Lisbon  ", "location", " Portugal ", "category", " City ");
        assertThat(e.get("title").asText()).isEqualTo("Lisbon");
        assertThat(e.get("location").asText()).isEqualTo("Portugal");
        assertThat(e.get("category").asText()).isEqualTo("City");
        assertThat(e.get("kind").asText()).isEqualTo("PLACE");
        assertThat(e.get("status").asText()).isEqualTo("WISHLIST");
        assertThat(e.get("visibility").asText()).isEqualTo("PRIVATE");
        assertThat(e.get("favorite").asBoolean()).isFalse();
        assertThat(e.get("mine").asBoolean()).isTrue();
        assertThat(e.get("images")).isEmpty();
        assertThat(e.get("author").get("displayName").asText()).isEqualTo("Ada Lovelace");
        assertThat(e.has("rating")).isFalse();
        assertThat(e.has("startDate")).isFalse();
    }

    @Test
    void invalidInputIsRefusedWithAHelpfulError() throws Exception {
        api.post("/api/v1/experiences", body("title", "  "), ada.access())
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        api.post("/api/v1/experiences", body("title", "x".repeat(201)), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/experiences", body("title", "T", "kind", "HOTEL"), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/experiences", body("title", "T", "status", "LATER"), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/experiences", body("title", "T", "visibility", "FRIENDS"), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/experiences", body("title", "T", "latitude", 91, "longitude", 0), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/experiences", body("title", "T", "latitude", 0, "longitude", -181), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/experiences", body("title", "T", "status", "DONE", "rating", 6), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/experiences", body("title", "T", "latitude", 38.7), ada.access())
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("BUSINESS_RULE_VIOLATION"));
        api.post("/api/v1/experiences", body("title", "T", "startDate", "2026-05-10", "endDate", "2026-05-01"), ada.access())
                .andExpect(status().isUnprocessableEntity());
        api.post("/api/v1/experiences", body("title", "T", "endDate", "2026-05-01"), ada.access()).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void coordinatesAreOptionalAndKeepTheirPrecision() throws Exception {
        JsonNode e = experience(ada, "latitude", 38.722252, "longitude", -9.139337);
        assertThat(e.get("latitude").decimalValue()).isEqualByComparingTo("38.722252");
        assertThat(e.get("longitude").decimalValue()).isEqualByComparingTo("-9.139337");
        assertThat(experience(ada).has("latitude")).isFalse();
    }

    // ---------- status ----------

    @Test
    void aLivedExperienceGetsADateAndMayBeRated() throws Exception {
        JsonNode e = experience(ada, "status", "DONE", "rating", 4);
        assertThat(e.get("status").asText()).isEqualTo("DONE");
        assertThat(e.get("startDate").asText()).isEqualTo(today());
        assertThat(e.get("rating").asInt()).isEqualTo(4);

        JsonNode past = experience(ada, "status", "DONE", "startDate", "2025-07-01", "endDate", "2025-07-15");
        assertThat(past.get("startDate").asText()).isEqualTo("2025-07-01");
        assertThat(past.get("endDate").asText()).isEqualTo("2025-07-15");
        assertThat(past.has("rating")).isFalse(); // a rating is optional
    }

    @Test
    void youCannotLiveInTheFuture() throws Exception {
        api.post("/api/v1/experiences", body("title", "T", "status", "DONE", "startDate", daysFromToday(3)), ada.access())
                .andExpect(status().isUnprocessableEntity());
        api.post("/api/v1/experiences", body("title", "T", "status", "DONE", "startDate", daysFromToday(-3), "endDate", daysFromToday(2)),
                ada.access()).andExpect(status().isUnprocessableEntity());
        JsonNode planned = experience(ada, "status", "PLANNED", "startDate", daysFromToday(30));
        api.json(HttpMethod.PUT, url(planned) + "/status", body("status", "DONE"), ada.access()).andExpect(status().isUnprocessableEntity());
        assertThat(getExperience(ada, planned).get("status").asText()).isEqualTo("PLANNED"); // nothing half-applied
    }

    @Test
    void onlyALivedExperienceKeepsARating() throws Exception {
        JsonNode wish = experience(ada, "status", "WISHLIST", "rating", 5);
        assertThat(wish.has("rating")).isFalse();

        JsonNode done = setStatus(ada, wish, "DONE");
        assertThat(done.get("startDate").asText()).isEqualTo(today());
        JsonNode rated = updateExperience(ada, done, "rating", 5);
        assertThat(rated.get("rating").asInt()).isEqualTo(5);

        JsonNode back = setStatus(ada, rated, "PLANNED");
        assertThat(back.has("rating")).isFalse();
        assertThat(back.get("startDate").asText()).isEqualTo(today()); // the date stays
        assertThat(updateExperience(ada, back, "rating", 3).has("rating")).isFalse();
    }

    @Test
    void anUpdateReplacesTheEditableFieldsAndClearsWhatIsAbsent() throws Exception {
        JsonNode e = experience(ada, "description", "d", "tips", "t", "location", "l", "category", "c", "latitude", 10, "longitude", 20,
                "startDate", "2026-01-01", "endDate", "2026-01-05", "favorite", true, "kind", "TRIP", "status", "PLANNED");
        JsonNode cleared = parse(api.json(HttpMethod.PUT, url(e), body("title", "Renamed", "version", e.get("version").asLong()),
                ada.access()).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(cleared.get("title").asText()).isEqualTo("Renamed");
        for (String f : List.of("description", "tips", "location", "category", "latitude", "longitude", "startDate", "endDate")) {
            assertThat(cleared.has(f)).as(f).isFalse();
        }
        // kind, status, favourite and visibility are unchanged when absent
        assertThat(cleared.get("kind").asText()).isEqualTo("TRIP");
        assertThat(cleared.get("status").asText()).isEqualTo("PLANNED");
        assertThat(cleared.get("favorite").asBoolean()).isTrue();
    }

    @Test
    void aStaleOrMissingVersionIsRefused() throws Exception {
        JsonNode e = experience(ada);
        updateExperience(ada, e, "title", "First edit");
        api.json(HttpMethod.PUT, url(e), body("title", "Second", "version", e.get("version").asLong()), ada.access())
                .andExpect(status().isConflict());
        api.json(HttpMethod.PUT, url(e), body("title", "Second"), ada.access())
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void favouritesAreToggledOnTheirOwn() throws Exception {
        JsonNode e = experience(ada);
        api.json(HttpMethod.PUT, url(e) + "/favorite", body("favorite", true), ada.access())
                .andExpect(status().isOk()).andExpect(jsonPath("$.favorite").value(true));
        assertThat(list(ada, "?favorite=true").get("items")).hasSize(1);
        api.json(HttpMethod.PUT, url(e) + "/favorite", body("favorite", false), ada.access())
                .andExpect(status().isOk()).andExpect(jsonPath("$.favorite").value(false));
        assertThat(list(ada, "?favorite=true").get("items")).isEmpty();
        api.json(HttpMethod.PUT, url(e) + "/favorite", body(), ada.access()).andExpect(status().isBadRequest());
    }

    @Test
    void theDatabaseItselfRefusesInconsistentExperiences() throws Exception {
        JsonNode e = experience(ada);
        String id = e.get("id").asText();
        assertThatThrownBy(() -> jdbc.update("update experiences set rating = 4 where id = ?::uuid", id))
                .isInstanceOf(DataIntegrityViolationException.class); // rated but not lived
        assertThatThrownBy(() -> jdbc.update("update experiences set latitude = 10 where id = ?::uuid", id))
                .isInstanceOf(DataIntegrityViolationException.class); // half a position
        assertThatThrownBy(() -> jdbc.update("update experiences set latitude = 95, longitude = 0 where id = ?::uuid", id))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("update experiences set end_date = '2026-01-02' where id = ?::uuid", id))
                .isInstanceOf(DataIntegrityViolationException.class); // an end without a start
        assertThatThrownBy(() -> jdbc.update("update experiences set start_date = '2026-01-05', end_date = '2026-01-02' where id = ?::uuid", id))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("update experiences set visibility = 'FRIENDS' where id = ?::uuid", id))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("update experiences set kind = 'HOTEL' where id = ?::uuid", id))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    // ---------- ownership ----------

    @Test
    void nobodyElseCanChangeOrDeleteMyExperiencesOrSeePrivateOnes() throws Exception {
        JsonNode e = experience(ada, "title", "Private trip");
        JsonNode photo = addPhoto(ada, e);

        api.get(url(e), bob.access()).andExpect(status().isNotFound());
        api.get(url(e)).andExpect(status().isNotFound());
        api.json(HttpMethod.PUT, url(e), body("title", "Hijacked", "version", e.get("version").asLong()), bob.access())
                .andExpect(status().isNotFound());
        api.json(HttpMethod.PUT, url(e) + "/status", body("status", "DONE"), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.PUT, url(e) + "/visibility", body("visibility", "PUBLIC"), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.PUT, url(e) + "/favorite", body("favorite", true), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.DELETE, url(e), null, bob.access()).andExpect(status().isNotFound());
        api.post(url(e) + "/images", body("fileId", upload(bob, "EXPERIENCE_IMAGE")), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.PUT, url(e) + "/images/" + photo.get("id").asText(), body("caption", "mine now"), bob.access())
                .andExpect(status().isNotFound());
        api.json(HttpMethod.DELETE, url(e) + "/images/" + photo.get("id").asText(), null, bob.access()).andExpect(status().isNotFound());
        api.get(photo.get("url").asText(), bob.access()).andExpect(status().isNotFound());

        assertThat(list(bob, "").get("totalItems").asInt()).isZero();
        assertThat(getJson(bob, "/api/v1/experiences/gallery").get("totalItems").asInt()).isZero();
        assertThat(getExperience(ada, e).get("title").asText()).isEqualTo("Private trip");
    }

    @Test
    void theOwnerListsAndStatsNeedASignedInUser() throws Exception {
        api.get("/api/v1/experiences").andExpect(status().isUnauthorized());
        api.get("/api/v1/experiences/stats").andExpect(status().isUnauthorized());
        api.get("/api/v1/experiences/gallery").andExpect(status().isUnauthorized());
        api.get("/api/v1/experiences/categories").andExpect(status().isUnauthorized());
    }

    // ---------- visibility ----------

    @Test
    void aPublicExperienceCanBeReadByAnyoneAndItsPhotosAreOpenedWithIt() throws Exception {
        JsonNode e = experience(ada, "title", "Open diary", "description", "Sunny", "tips", "Go early");
        JsonNode photo = addPhoto(ada, e, "caption", "Sunrise");
        api.get(photo.get("url").asText()).andExpect(status().isNotFound()); // private so far

        JsonNode published = setVisibility(ada, e, "PUBLIC");
        assertThat(published.get("visibility").asText()).isEqualTo("PUBLIC");

        // an anonymous reader and another signed-in user both see it, without ownership rights
        for (JsonNode seen : List.of(parse(api.get(url(e)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString()),
                getExperience(bob, e))) {
            assertThat(seen.get("title").asText()).isEqualTo("Open diary");
            assertThat(seen.get("tips").asText()).isEqualTo("Go early");
            assertThat(seen.get("mine").asBoolean()).isFalse();
            assertThat(seen.get("author").get("displayName").asText()).isEqualTo("Ada Lovelace");
            assertThat(seen.get("images")).hasSize(1);
        }
        assertThat(api.get(url(e)).andReturn().getResponse().getContentAsString()).doesNotContain("@example.com");
        api.get(photo.get("url").asText()).andExpect(status().isOk());
        assertThat(getExperience(ada, e).get("mine").asBoolean()).isTrue();

        // a photo added later to a public experience is public at once
        JsonNode later = addPhoto(ada, e);
        api.get(later.get("url").asText()).andExpect(status().isOk());

        // another user's list never includes it, and they cannot edit it
        assertThat(list(bob, "").get("totalItems").asInt()).isZero();
        api.json(HttpMethod.PUT, url(e), body("title", "Hijacked", "version", published.get("version").asLong()), bob.access())
                .andExpect(status().isNotFound());

        setVisibility(ada, e, "PRIVATE");
        api.get(url(e)).andExpect(status().isNotFound());
        api.get(url(e), bob.access()).andExpect(status().isNotFound());
        api.get(photo.get("url").asText()).andExpect(status().isNotFound());
        api.get(later.get("url").asText()).andExpect(status().isNotFound());
    }

    @Test
    void visibilityCanAlsoBeChangedByEditingTheExperience() throws Exception {
        JsonNode e = experience(ada);
        JsonNode photo = addPhoto(ada, e);
        JsonNode pub = updateExperience(ada, e, "visibility", "PUBLIC");
        api.get(url(e)).andExpect(status().isOk());
        api.get(photo.get("url").asText()).andExpect(status().isOk());
        updateExperience(ada, pub, "visibility", "PRIVATE");
        api.get(url(e)).andExpect(status().isNotFound());
        api.get(photo.get("url").asText()).andExpect(status().isNotFound());
    }

    @Test
    void thePublicReadDoesNotOpenOtherRoutes() throws Exception {
        JsonNode e = experience(ada);
        setVisibility(ada, e, "PUBLIC");
        api.get(url(e)).andExpect(status().isOk());
        api.json(HttpMethod.PUT, url(e), body("title", "x", "version", 1)).andExpect(status().is4xxClientError()); // no session
        api.get(url(e) + "/images").andExpect(status().is4xxClientError());
    }

    // ---------- listing ----------

    @Test
    void listingFiltersSortsAndPages() throws Exception {
        JsonNode lisbon = experience(ada, "title", "Lisbon", "location", "Portugal", "category", "City", "status", "DONE",
                "startDate", "2025-06-01", "rating", 5, "favorite", true);
        JsonNode alps = experience(ada, "title", "Hike in the Alps", "location", "Chamonix", "category", "Hiking", "kind", "ACTIVITY",
                "status", "PLANNED", "startDate", daysFromToday(40));
        experience(ada, "title", "100% sunshine", "description", "someday");
        JsonNode tour = experience(ada, "title", "Japan tour", "kind", "TRIP", "status", "DONE", "startDate", "2024-04-01", "rating", 3);
        setVisibility(ada, tour, "PUBLIC");
        experience(bob, "title", "Bob's Lisbon", "location", "Portugal");

        assertThat(list(ada, "").get("totalItems").asInt()).isEqualTo(4);
        assertThat(list(ada, "?status=DONE").get("items")).hasSize(2);
        assertThat(list(ada, "?kind=TRIP").get("items").get(0).get("title").asText()).isEqualTo("Japan tour");
        assertThat(list(ada, "?category=hiking").get("items").get(0).get("id").asText()).isEqualTo(alps.get("id").asText());
        assertThat(list(ada, "?favorite=true").get("items").get(0).get("id").asText()).isEqualTo(lisbon.get("id").asText());
        assertThat(list(ada, "?visibility=PUBLIC").get("items")).hasSize(1);
        assertThat(list(ada, "?q=LISBON").get("items")).hasSize(1); // case-insensitive, never Bob's
        assertThat(list(ada, "?q=chamonix").get("items")).hasSize(1); // also searches the location
        assertThat(list(ada, "?q=someday").get("items")).hasSize(1); // and the description
        assertThat(list(ada, "?q=%").get("items")).hasSize(1); // a literal percent sign, not a wildcard
        assertThat(list(ada, "?q=zzz").get("items")).isEmpty();

        JsonNode byDate = list(ada, "?sort=date&dir=desc");
        assertThat(byDate.get("items").findValuesAsText("title")).containsExactly("Hike in the Alps", "Lisbon", "Japan tour", "100% sunshine");
        JsonNode byDateAsc = list(ada, "?sort=date&dir=asc");
        assertThat(byDateAsc.get("items").findValuesAsText("title")).containsExactly("Japan tour", "Lisbon", "Hike in the Alps", "100% sunshine"); // undated last
        assertThat(list(ada, "?sort=rating&dir=desc").get("items").get(0).get("title").asText()).isEqualTo("Lisbon");
        assertThat(list(ada, "?sort=title&dir=asc").get("items").get(0).get("title").asText()).isEqualTo("100% sunshine");

        JsonNode firstPage = list(ada, "?size=3&sort=created&dir=asc");
        assertThat(firstPage.get("items")).hasSize(3);
        assertThat(firstPage.get("totalPages").asInt()).isEqualTo(2);
        assertThat(list(ada, "?size=3&page=1&sort=created&dir=asc").get("items")).hasSize(1);

        api.get("/api/v1/experiences?sort=password", ada.access()).andExpect(status().isBadRequest());
        api.get("/api/v1/experiences?status=NOPE", ada.access()).andExpect(status().isBadRequest());
    }

    // ---------- photos ----------

    @Test
    void photosCarryACaptionAndOnePhotoCanBeTheCover() throws Exception {
        JsonNode e = experience(ada);
        JsonNode first = addPhoto(ada, e, "caption", "  First ");
        JsonNode second = addPhoto(ada, e);
        assertThat(first.get("caption").asText()).isEqualTo("First");
        assertThat(first.get("cover").asBoolean()).isFalse();

        // no flagged cover: the first photo stands in
        assertThat(list(ada, "").get("items").get(0).get("coverUrl").asText()).isEqualTo(first.get("url").asText());
        assertThat(getExperience(ada, e).get("coverUrl").asText()).isEqualTo(first.get("url").asText());

        String secondUrl = url(e) + "/images/" + second.get("id").asText();
        api.json(HttpMethod.PUT, secondUrl, body("cover", true), ada.access())
                .andExpect(status().isOk()).andExpect(jsonPath("$.cover").value(true));
        JsonNode detail = getExperience(ada, e);
        assertThat(detail.get("coverUrl").asText()).isEqualTo(second.get("url").asText());
        assertThat(detail.get("images").get(0).get("id").asText()).isEqualTo(second.get("id").asText()); // the cover comes first
        assertThat(list(ada, "").get("items").get(0).get("coverUrl").asText()).isEqualTo(second.get("url").asText());

        // flagging another one moves the cover, it never ends up on two
        api.json(HttpMethod.PUT, url(e) + "/images/" + first.get("id").asText(), body("cover", true, "caption", "First"), ada.access())
                .andExpect(status().isOk());
        assertThat(getExperience(ada, e).get("images").findValues("cover").stream().filter(JsonNode::asBoolean).count()).isEqualTo(1);
        assertThat(getExperience(ada, e).get("coverUrl").asText()).isEqualTo(first.get("url").asText());

        // a new photo may take the cover at once
        JsonNode third = addPhoto(ada, e, "cover", true);
        assertThat(getExperience(ada, e).get("coverUrl").asText()).isEqualTo(third.get("url").asText());
        assertThat(jdbc.queryForObject("select count(*) from experience_images where experience_id = ?::uuid and is_cover", Integer.class,
                e.get("id").asText())).isEqualTo(1);

        // editing the caption alone leaves the cover alone, and an absent caption clears it
        JsonNode edited = parse(api.json(HttpMethod.PUT, url(e) + "/images/" + third.get("id").asText(), body(), ada.access())
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(edited.get("cover").asBoolean()).isTrue();
        assertThat(edited.has("caption")).isFalse();
    }

    @Test
    void aPhotoMustBeMyOwnUnusedExperienceImage() throws Exception {
        JsonNode e = experience(ada);
        String mine = upload(ada, "EXPERIENCE_IMAGE");
        api.post(url(e) + "/images", body("fileId", upload(bob, "EXPERIENCE_IMAGE")), ada.access()).andExpect(status().isNotFound());
        api.post(url(e) + "/images", body("fileId", upload(ada, "POST_COVER")), ada.access()).andExpect(status().isBadRequest());
        api.post(url(e) + "/images", body("fileId", upload(ada, "PROJECT_IMAGE")), ada.access()).andExpect(status().isBadRequest());
        api.post(url(e) + "/images", body("fileId", UUID.randomUUID().toString()), ada.access()).andExpect(status().isNotFound());
        api.post(url(e) + "/images", body(), ada.access()).andExpect(status().isBadRequest());
        api.post(url(e) + "/images", body("fileId", mine), ada.access()).andExpect(status().isCreated());
        api.post(url(e) + "/images", body("fileId", mine), ada.access()).andExpect(status().isConflict());
        JsonNode other = experience(ada, "title", "Other");
        api.post(url(other) + "/images", body("fileId", mine), ada.access()).andExpect(status().isConflict()); // one experience only
    }

    @Test
    void deletingAPhotoDeletesItsFile() throws Exception {
        JsonNode e = experience(ada);
        JsonNode photo = addPhoto(ada, e);
        assertThat(fileRowExists(fileId(photo))).isTrue();
        api.json(HttpMethod.DELETE, url(e) + "/images/" + photo.get("id").asText(), null, ada.access()).andExpect(status().isNoContent());
        assertThat(fileRowExists(fileId(photo))).isFalse();
        assertThat(getExperience(ada, e).get("images")).isEmpty();
        assertThat(getExperience(ada, e).has("coverUrl")).isFalse();
    }

    @Test
    void theGalleryGathersEveryPhotoNewestFirst() throws Exception {
        JsonNode lisbon = experience(ada, "title", "Lisbon", "location", "Portugal");
        JsonNode alps = experience(ada, "title", "Alps");
        JsonNode first = addPhoto(ada, lisbon, "caption", "one");
        addPhoto(ada, alps, "caption", "two");
        JsonNode third = addPhoto(ada, lisbon, "caption", "three");
        addPhoto(bob, experience(bob), "caption", "bob's");

        JsonNode all = getJson(ada, "/api/v1/experiences/gallery");
        assertThat(all.get("totalItems").asInt()).isEqualTo(3);
        assertThat(all.get("items").get(0).get("id").asText()).isEqualTo(third.get("id").asText());
        assertThat(all.get("items").get(0).get("experienceTitle").asText()).isEqualTo("Lisbon");
        assertThat(all.get("items").get(0).get("location").asText()).isEqualTo("Portugal");
        assertThat(all.get("items").get(2).get("id").asText()).isEqualTo(first.get("id").asText());

        assertThat(getJson(ada, "/api/v1/experiences/gallery?experienceId=" + lisbon.get("id").asText()).get("items")).hasSize(2);
        assertThat(getJson(ada, "/api/v1/experiences/gallery?experienceId=" + UUID.randomUUID()).get("items")).isEmpty();
        JsonNode paged = getJson(ada, "/api/v1/experiences/gallery?size=2&page=1");
        assertThat(paged.get("items")).hasSize(1);
        assertThat(paged.get("last").asBoolean()).isTrue();
    }

    // ---------- deleting ----------

    @Test
    void deletingAnExperienceRemovesItsPhotosAndFiles() throws Exception {
        JsonNode e = experience(ada);
        JsonNode photo = addPhoto(ada, e);
        JsonNode survivor = experience(ada, "title", "Survivor");
        String id = e.get("id").asText();

        api.json(HttpMethod.DELETE, url(e), null, ada.access()).andExpect(status().isNoContent());

        api.get(url(e), ada.access()).andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("select count(*) from experience_images where experience_id = ?::uuid", Integer.class, id)).isZero();
        assertThat(fileRowExists(fileId(photo))).isFalse();
        getExperience(ada, survivor);
    }

    // ---------- dashboard ----------

    @Test
    void theDashboardSummarisesMyExperiences() throws Exception {
        experience(ada, "title", "Someday", "category", "City");
        experience(ada, "title", "Later", "status", "PLANNED", "startDate", daysFromToday(60), "category", "City");
        JsonNode soon = experience(ada, "title", "Soon", "status", "PLANNED", "startDate", daysFromToday(10), "category", "Hiking");
        experience(ada, "title", "Undated plan", "status", "PLANNED");
        JsonNode recent = experience(ada, "title", "Recent", "status", "DONE", "startDate", today(), "favorite", true);
        experience(ada, "title", "Old", "status", "DONE", "startDate", "2020-01-01");
        addPhoto(ada, recent);
        experience(bob, "title", "Not mine", "status", "DONE");

        JsonNode stats = getJson(ada, "/api/v1/experiences/stats");
        assertThat(stats.get("total").asInt()).isEqualTo(6);
        assertThat(stats.get("wishlist").asInt()).isEqualTo(1);
        assertThat(stats.get("planned").asInt()).isEqualTo(3);
        assertThat(stats.get("done").asInt()).isEqualTo(2);
        assertThat(stats.get("favorites").asInt()).isEqualTo(1);
        assertThat(stats.get("visitedThisYear").asInt()).isEqualTo(1);
        assertThat(stats.get("photos").asInt()).isEqualTo(1);

        assertThat(stats.get("upcoming").findValuesAsText("title")).containsExactly("Soon", "Later", "Undated plan"); // soonest first
        assertThat(stats.get("upcoming").get(0).get("id").asText()).isEqualTo(soon.get("id").asText());
        assertThat(stats.get("recent").findValuesAsText("title")).containsExactly("Recent", "Old");
        assertThat(stats.get("recent").get(0).has("coverUrl")).isTrue();

        JsonNode months = stats.get("visitedPerMonth");
        assertThat(months).hasSize(12);
        assertThat(months.get(11).get("month").asText()).isEqualTo(YearMonth.now(clock).toString());
        assertThat(months.get(11).get("count").asInt()).isEqualTo(1);

        JsonNode categories = getJson(ada, "/api/v1/experiences/categories");
        assertThat(categories.get(0).get("category").asText()).isEqualTo("City");
        assertThat(categories.get(0).get("count").asInt()).isEqualTo(2);
        assertThat(categories).hasSize(2);

        JsonNode empty = getJson(api.signUp(emails, uniqueEmail(), "New Traveller"), "/api/v1/experiences/stats");
        assertThat(empty.get("total").asInt()).isZero();
        assertThat(empty.get("upcoming")).isEmpty();
    }

    // ---------- account deletion ----------

    @Test
    void deletingTheAccountRemovesEveryExperience() throws Exception {
        String email = uniqueEmail();
        Session doomed = api.signUp(emails, email, "Doomed Traveller");
        UUID userId = jdbc.queryForObject("select id from users where email = ?", UUID.class, email);
        JsonNode e = experience(doomed, "title", "Gone");
        setVisibility(doomed, e, "PUBLIC");
        JsonNode photo = addPhoto(doomed, e);
        JsonNode survivor = experience(ada, "title", "Survivor");

        api.json(HttpMethod.DELETE, "/api/v1/users/me", Map.of("password", PASSWORD), doomed.access())
                .andExpect(status().isNoContent());

        for (String t : List.of("experiences", "experience_images")) {
            assertThat(jdbc.queryForObject("select count(*) from " + t + " where owner_id = ?", Integer.class, userId)).as(t).isZero();
        }
        assertThat(fileRowExists(fileId(photo))).isFalse();
        api.get(url(e)).andExpect(status().isNotFound());
        getExperience(ada, survivor);
    }
}
