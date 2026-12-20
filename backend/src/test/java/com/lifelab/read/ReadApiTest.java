package com.lifelab.read;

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

class ReadApiTest extends AbstractIntegrationTest {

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

    JsonNode book(Session s, Object... kv) throws Exception {
        Map<String, Object> b = body("title", "A Book");
        b.putAll(body(kv));
        return parse(api.post("/api/v1/books", b, s.access()).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
    }

    JsonNode updateBook(Session s, JsonNode book, Object... kv) throws Exception {
        Map<String, Object> b = body("title", book.get("title").asText(), "version", book.get("version").asLong());
        b.putAll(body(kv));
        return parse(api.json(HttpMethod.PUT, bookUrl(book), b, s.access()).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }

    JsonNode progress(Session s, JsonNode book, int page) throws Exception {
        return parse(api.json(HttpMethod.PUT, bookUrl(book) + "/progress", body("currentPage", page), s.access())
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    String bookUrl(JsonNode b) {
        return "/api/v1/books/" + b.get("id").asText();
    }

    JsonNode getBook(Session s, JsonNode b) throws Exception {
        return parse(api.get(bookUrl(b), s.access()).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }

    JsonNode list(Session s, String query) throws Exception {
        return parse(api.get("/api/v1/books" + query, s.access()).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }

    JsonNode getJson(Session s, String path) throws Exception {
        return parse(api.get(path, s.access()).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    String today() {
        return LocalDate.now(clock).toString();
    }

    String uploadCover(Session s, String purpose) throws Exception {
        var file = new MockMultipartFile("file", "c.png", "image/png", TestImages.png(200, 300));
        return parse(api.upload(HttpMethod.POST, "/api/v1/files", file, Map.of("purpose", purpose), s.access())
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asText();
    }

    boolean fileRowExists(String id) {
        return jdbc.queryForObject("select count(*) from stored_files where id = ?::uuid", Integer.class, id) > 0;
    }

    // ---------- create & validate ----------

    @Test
    void aBookStartsPlannedAndUnread() throws Exception {
        JsonNode b = book(ada, "title", "  Dune  ", "author", " Frank Herbert ", "category", "Sci-Fi");
        assertThat(b.get("title").asText()).isEqualTo("Dune");
        assertThat(b.get("author").asText()).isEqualTo("Frank Herbert");
        assertThat(b.get("status").asText()).isEqualTo("PLANNED");
        assertThat(b.get("currentPage").asInt()).isZero();
        assertThat(b.has("progressPercent")).isFalse(); // unknown page count
        assertThat(b.get("version").asLong()).isZero();
        assertThat(b.has("startedOn")).isFalse();
    }

    @Test
    void inputIsValidated() throws Exception {
        api.post("/api/v1/books", body("title", "  "), ada.access()).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        api.post("/api/v1/books", body(), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/books", body("title", "x".repeat(201)), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/books", body("title", "T", "totalPages", 0), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/books", body("title", "T", "rating", 6), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/books", body("title", "T", "rating", 0), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/books", body("title", "T", "status", "FINISHED"), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/books", body("title", "T", "review", "x".repeat(10_001)), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/books", body("title", "T", "startedOn", "not-a-date"), ada.access()).andExpect(status().isBadRequest());
    }

    @Test
    void addingAnAlreadyFinishedBookFillsInTheBlanks() throws Exception {
        JsonNode b = book(ada, "title", "Old favourite", "totalPages", 300, "status", "COMPLETED", "rating", 5, "review", "  Loved it  ");
        assertThat(b.get("status").asText()).isEqualTo("COMPLETED");
        assertThat(b.get("currentPage").asInt()).isEqualTo(300);
        assertThat(b.get("progressPercent").asInt()).isEqualTo(100);
        assertThat(b.get("finishedOn").asText()).isEqualTo(today());
        assertThat(b.get("rating").asInt()).isEqualTo(5);
        assertThat(b.get("review").asText()).isEqualTo("Loved it");
    }

    // ---------- progress and status ----------

    @Test
    void progressMovesTheStatusAlongWithThePage() throws Exception {
        JsonNode b = book(ada, "totalPages", 200);

        JsonNode started = progress(ada, b, 50);
        assertThat(started.get("status").asText()).isEqualTo("READING");
        assertThat(started.get("startedOn").asText()).isEqualTo(today());
        assertThat(started.get("progressPercent").asInt()).isEqualTo(25);

        JsonNode done = progress(ada, b, 200);
        assertThat(done.get("status").asText()).isEqualTo("COMPLETED");
        assertThat(done.get("finishedOn").asText()).isEqualTo(today());
        assertThat(done.get("progressPercent").asInt()).isEqualTo(100);

        JsonNode reopened = progress(ada, b, 199);
        assertThat(reopened.get("status").asText()).isEqualTo("READING");
        assertThat(reopened.has("finishedOn")).isFalse();

        JsonNode reset = progress(ada, b, 0);
        assertThat(reset.get("status").asText()).isEqualTo("PLANNED");
        assertThat(reset.has("startedOn")).isFalse();
    }

    @Test
    void progressRulesAreEnforced() throws Exception {
        JsonNode b = book(ada, "totalPages", 100);
        api.json(HttpMethod.PUT, bookUrl(b) + "/progress", body("currentPage", 101), ada.access())
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE_VIOLATION"));
        api.json(HttpMethod.PUT, bookUrl(b) + "/progress", body("currentPage", -1), ada.access()).andExpect(status().isBadRequest());
        api.json(HttpMethod.PUT, bookUrl(b) + "/progress", body(), ada.access()).andExpect(status().isBadRequest());
        assertThat(getBook(ada, b).get("currentPage").asInt()).isZero();

        // setting the same page again changes nothing and logs nothing
        progress(ada, b, 10);
        progress(ada, b, 10);
        assertThat(jdbc.queryForObject("select count(*) from reading_progress where book_id = ?::uuid", Integer.class,
                b.get("id").asText())).isEqualTo(1);
    }

    @Test
    void withoutAPageCountABookNeverFinishesByItself() throws Exception {
        JsonNode b = book(ada);
        JsonNode r = progress(ada, b, 5000);
        assertThat(r.get("status").asText()).isEqualTo("READING");
        assertThat(r.has("progressPercent")).isFalse();
    }

    @Test
    void everyPageChangeIsLoggedWithItsDelta() throws Exception {
        JsonNode b = book(ada, "totalPages", 100);
        progress(ada, b, 30);
        progress(ada, b, 50);
        progress(ada, b, 45); // a correction
        List<Integer> deltas = jdbc.queryForList("select delta from reading_progress where book_id = ?::uuid",
                Integer.class, b.get("id").asText());
        assertThat(deltas).containsExactlyInAnyOrder(30, 20, -5);
    }

    // ---------- update ----------

    @Test
    void updatingKeepsStatusPagesAndDatesConsistent() throws Exception {
        JsonNode b = book(ada, "totalPages", 100);
        progress(ada, b, 40);
        b = getBook(ada, b);

        JsonNode completed = updateBook(ada, b, "totalPages", 100, "status", "COMPLETED");
        assertThat(completed.get("currentPage").asInt()).isEqualTo(100);
        assertThat(completed.get("finishedOn").asText()).isEqualTo(today());

        JsonNode planned = updateBook(ada, completed, "totalPages", 100, "status", "PLANNED");
        assertThat(planned.get("currentPage").asInt()).isZero();
        assertThat(planned.has("startedOn")).isFalse();
        assertThat(planned.has("finishedOn")).isFalse();

        JsonNode reading = updateBook(ada, planned, "status", "READING", "startedOn", "2026-03-01");
        assertThat(reading.get("startedOn").asText()).isEqualTo("2026-03-01");
        assertThat(reading.has("totalPages")).isFalse(); // a full replacement: omitted means cleared
    }

    @Test
    void impossibleCombinationsAreRefused() throws Exception {
        JsonNode b = book(ada, "totalPages", 100);
        progress(ada, b, 60);
        b = getBook(ada, b);
        long version = b.get("version").asLong();

        api.json(HttpMethod.PUT, bookUrl(b), body("title", "T", "version", version, "totalPages", 50), ada.access())
                .andExpect(status().isUnprocessableEntity()); // fewer pages than already read
        api.json(HttpMethod.PUT, bookUrl(b), body("title", "T", "version", version, "totalPages", 100, "status", "COMPLETED",
                "startedOn", "2026-05-10", "finishedOn", "2026-05-01"), ada.access())
                .andExpect(status().isUnprocessableEntity()); // finished before it started
        assertThat(getBook(ada, b).get("status").asText()).isEqualTo("READING"); // nothing half-applied
    }

    @Test
    void aStaleVersionIsRejectedAndMissingVersionIsABadRequest() throws Exception {
        JsonNode b = book(ada);
        updateBook(ada, b, "title", "Renamed");
        api.json(HttpMethod.PUT, bookUrl(b), body("title", "Lost update", "version", 0), ada.access())
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CONFLICT"));
        api.json(HttpMethod.PUT, bookUrl(b), body("title", "No version"), ada.access()).andExpect(status().isBadRequest());
        assertThat(getBook(ada, b).get("title").asText()).isEqualTo("Renamed");
    }

    @Test
    void ratingAndReviewCanBeSetAndCleared() throws Exception {
        JsonNode b = book(ada);
        JsonNode rated = updateBook(ada, b, "rating", 4, "review", "Good");
        assertThat(rated.get("rating").asInt()).isEqualTo(4);
        JsonNode cleared = updateBook(ada, rated, "title", "A Book");
        assertThat(cleared.has("rating")).isFalse();
        assertThat(cleared.has("review")).isFalse();
    }

    @Test
    void theDatabaseItselfRefusesInconsistentBooks() throws Exception {
        JsonNode b = book(ada, "totalPages", 10);
        String id = b.get("id").asText();
        assertThatThrownBy(() -> jdbc.update("update books set status = 'COMPLETED' where id = ?::uuid", id))
                .isInstanceOf(DataIntegrityViolationException.class); // completed without a finish date
        assertThatThrownBy(() -> jdbc.update("update books set current_page = 3 where id = ?::uuid", id))
                .isInstanceOf(DataIntegrityViolationException.class); // planned but pages read
        assertThatThrownBy(() -> jdbc.update("update books set status = 'READING', current_page = 11 where id = ?::uuid", id))
                .isInstanceOf(DataIntegrityViolationException.class); // beyond the last page
        assertThatThrownBy(() -> jdbc.update("update books set rating = 9 where id = ?::uuid", id))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    // ---------- ownership ----------

    @Test
    void nobodyElseCanSeeChangeOrDeleteMyBooks() throws Exception {
        JsonNode b = book(ada, "title", "Private reading");
        api.get(bookUrl(b), bob.access()).andExpect(status().isNotFound());
        api.get(bookUrl(b)).andExpect(status().isUnauthorized());
        api.json(HttpMethod.PUT, bookUrl(b), body("title", "x", "version", 0), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.PUT, bookUrl(b) + "/progress", body("currentPage", 1), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.DELETE, bookUrl(b), null, bob.access()).andExpect(status().isNotFound());
        api.get(bookUrl(b) + "/notes", bob.access()).andExpect(status().isNotFound());
        api.post(bookUrl(b) + "/notes", body("type", "NOTE", "content", "hi"), bob.access()).andExpect(status().isNotFound());
        assertThat(list(bob, "").get("totalItems").asInt()).isZero();
        assertThat(getBook(ada, b).get("title").asText()).isEqualTo("Private reading");
    }

    @Test
    void everythingNeedsASession() throws Exception {
        for (String path : List.of("/api/v1/books", "/api/v1/books/stats", "/api/v1/books/categories",
                "/api/v1/reading-links", "/api/v1/reading-lists")) {
            api.get(path).andExpect(status().isUnauthorized());
        }
        api.post("/api/v1/books", body("title", "x")).andExpect(status().isUnauthorized());
    }

    // ---------- listing ----------

    @Test
    void theLibraryFiltersSearchesSortsAndPagesOverMyOwnBooksOnly() throws Exception {
        book(ada, "title", "Dune", "author", "Frank Herbert", "category", "Sci-Fi", "status", "COMPLETED", "rating", 5);
        book(ada, "title", "Emma", "author", "Jane Austen", "category", "classics", "status", "READING", "rating", 3);
        book(ada, "title", "100% Pure", "author", "Someone", "category", "Classics");
        book(bob, "title", "Dune by Bob", "category", "Sci-Fi");

        assertThat(list(ada, "").get("totalItems").asInt()).isEqualTo(3);
        assertThat(list(ada, "?status=COMPLETED").get("items").get(0).get("title").asText()).isEqualTo("Dune");
        assertThat(list(ada, "?category=CLASSICS").get("totalItems").asInt()).isEqualTo(2); // case-insensitive
        assertThat(list(ada, "?q=herbert").get("totalItems").asInt()).isEqualTo(1);          // author
        assertThat(list(ada, "?q=dune").get("totalItems").asInt()).isEqualTo(1);             // never Bob's
        assertThat(list(ada, "?q=100%").get("totalItems").asInt()).isEqualTo(1);             // % is literal
        assertThat(list(ada, "?q=%").get("totalItems").asInt()).isEqualTo(1);
        assertThat(list(ada, "?minRating=4").get("totalItems").asInt()).isEqualTo(1);
        assertThat(list(ada, "?minRating=3").get("totalItems").asInt()).isEqualTo(2);

        List<String> byTitle = list(ada, "?sort=title&dir=asc").get("items").findValuesAsText("title");
        assertThat(byTitle).containsExactly("100% Pure", "Dune", "Emma");
        assertThat(list(ada, "?sort=author&dir=desc").get("items").get(0).get("author").asText()).isEqualTo("Someone");
        JsonNode p1 = list(ada, "?sort=title&dir=asc&size=2&page=0");
        assertThat(p1.get("items")).hasSize(2);
        assertThat(p1.get("totalPages").asInt()).isEqualTo(2);
        assertThat(list(ada, "?size=500").get("size").asInt()).isEqualTo(50);

        assertThat(list(ada, "").get("items").get(0).has("review")).isFalse(); // summaries stay light
        api.get("/api/v1/books?sort=password", ada.access()).andExpect(status().isBadRequest());
        api.get("/api/v1/books?status=NOPE", ada.access()).andExpect(status().isBadRequest());

        JsonNode categories = getJson(ada, "/api/v1/books/categories");
        assertThat(categories.size()).isBetween(2, 3); // case variants may be merged or listed as typed
    }

    // ---------- notes & quotes ----------

    @Test
    void notesAndQuotationsBelongToABook() throws Exception {
        JsonNode b = book(ada, "totalPages", 100);
        String url = bookUrl(b) + "/notes";

        JsonNode quote = parse(api.post(url, body("type", "QUOTE", "content", "  Fear is the mind-killer.  ", "page", 12), ada.access())
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        assertThat(quote.get("content").asText()).isEqualTo("Fear is the mind-killer.");
        assertThat(quote.get("page").asInt()).isEqualTo(12);
        JsonNode note = parse(api.post(url, body("type", "NOTE", "content", "Reread chapter 3"), ada.access())
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        assertThat(note.has("page")).isFalse();

        assertThat(getJson(ada, url)).hasSize(2);
        assertThat(getJson(ada, url + "?type=QUOTE")).hasSize(1);

        JsonNode edited = parse(api.json(HttpMethod.PUT, url + "/" + note.get("id").asText(),
                        body("type", "QUOTE", "content", "Now a quote", "page", 40), ada.access())
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(edited.get("type").asText()).isEqualTo("QUOTE");

        api.post(url, body("type", "NOTE", "content", "  "), ada.access()).andExpect(status().isBadRequest());
        api.post(url, body("content", "no type"), ada.access()).andExpect(status().isBadRequest());
        api.post(url, body("type", "NOTE", "content", "x".repeat(5001)), ada.access()).andExpect(status().isBadRequest());
        api.post(url, body("type", "NOTE", "content", "x", "page", 0), ada.access()).andExpect(status().isBadRequest());
        api.post(url, body("type", "NOTE", "content", "x", "page", 101), ada.access()).andExpect(status().isUnprocessableEntity());

        String quoteUrl = url + "/" + quote.get("id").asText();
        api.json(HttpMethod.DELETE, quoteUrl, null, bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.PUT, quoteUrl, body("type", "NOTE", "content", "hijack"), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.DELETE, quoteUrl, null, ada.access()).andExpect(status().isNoContent());
        assertThat(getJson(ada, url)).hasSize(1);
    }

    @Test
    void deletingABookDeletesItsNotesProgressAndListEntries() throws Exception {
        JsonNode b = book(ada, "totalPages", 100);
        String id = b.get("id").asText();
        api.post(bookUrl(b) + "/notes", body("type", "NOTE", "content", "x"), ada.access()).andExpect(status().isCreated());
        progress(ada, b, 10);
        JsonNode lst = parse(api.post("/api/v1/reading-lists", body("name", "Shelf"), ada.access())
                .andReturn().getResponse().getContentAsString());
        String listUrl = "/api/v1/reading-lists/" + lst.get("id").asText();
        api.post(listUrl + "/books", body("bookId", id), ada.access()).andExpect(status().isOk());

        api.json(HttpMethod.DELETE, bookUrl(b), null, ada.access()).andExpect(status().isNoContent());
        for (String t : List.of("reading_notes", "reading_progress", "reading_list_books")) {
            assertThat(jdbc.queryForObject("select count(*) from " + t + " where book_id = ?::uuid", Integer.class, id))
                    .as(t).isZero();
        }
        api.get(listUrl, ada.access()).andExpect(status().isOk()).andExpect(jsonPath("$.bookCount").value(0)); // the list survives
    }

    // ---------- covers ----------

    @Test
    void coversAreOwnedTypedUniqueAndCleanedUp() throws Exception {
        String first = uploadCover(ada, "BOOK_COVER");
        JsonNode b = book(ada, "coverFileId", first);
        assertThat(b.get("coverUrl").asText()).endsWith(first);

        api.post("/api/v1/books", body("title", "T", "coverFileId", uploadCover(bob, "BOOK_COVER")), ada.access())
                .andExpect(status().isNotFound());
        api.post("/api/v1/books", body("title", "T", "coverFileId", uploadCover(ada, "POST_COVER")), ada.access())
                .andExpect(status().isBadRequest());
        api.post("/api/v1/books", body("title", "T", "coverFileId", first), ada.access()).andExpect(status().isConflict());

        String second = uploadCover(ada, "BOOK_COVER");
        JsonNode swapped = updateBook(ada, b, "coverFileId", second);
        assertThat(fileRowExists(first)).isFalse();
        JsonNode removed = updateBook(ada, swapped, "title", "A Book");
        assertThat(removed.has("coverUrl")).isFalse();
        assertThat(fileRowExists(second)).isFalse();

        String third = uploadCover(ada, "BOOK_COVER");
        JsonNode withCover = updateBook(ada, removed, "coverFileId", third);
        api.json(HttpMethod.DELETE, bookUrl(withCover), null, ada.access()).andExpect(status().isNoContent());
        assertThat(fileRowExists(third)).isFalse();
    }

    // ---------- reading dashboard ----------

    @Test
    void theDashboardSummarisesMyReadingAndNobodyElses() throws Exception {
        JsonNode done = book(ada, "title", "Done", "totalPages", 100, "status", "COMPLETED", "rating", 5, "category", "Fiction");
        JsonNode current = book(ada, "title", "Now", "totalPages", 400, "category", "Fiction");
        progress(ada, current, 100);
        book(ada, "title", "Later");
        book(bob, "title", "Bob's", "totalPages", 50, "status", "COMPLETED");

        api.post(bookUrl(done) + "/notes", body("type", "QUOTE", "content", "q1"), ada.access());
        api.post(bookUrl(done) + "/notes", body("type", "QUOTE", "content", "q2"), ada.access());
        api.post(bookUrl(done) + "/notes", body("type", "NOTE", "content", "n1"), ada.access());
        api.post("/api/v1/reading-links", body("url", "https://example.com/a"), ada.access());
        api.post("/api/v1/reading-links", body("url", "https://example.com/b"), ada.access());

        JsonNode s = getJson(ada, "/api/v1/books/stats");
        assertThat(s.get("totalBooks").asInt()).isEqualTo(3);
        assertThat(s.get("planned").asInt()).isEqualTo(1);
        assertThat(s.get("reading").asInt()).isEqualTo(1);
        assertThat(s.get("completed").asInt()).isEqualTo(1);
        assertThat(s.get("totalPagesRead").asInt()).isEqualTo(200); // 100 finished + 100 so far
        assertThat(s.get("completedThisYear").asInt()).isEqualTo(1);
        assertThat(s.get("averageRating").asDouble()).isEqualTo(5.0);
        assertThat(s.get("notes").asInt()).isEqualTo(1);
        assertThat(s.get("quotes").asInt()).isEqualTo(2);
        assertThat(s.get("unreadLinks").asInt()).isEqualTo(2);
        assertThat(s.get("readingNow")).hasSize(1);
        assertThat(s.get("readingNow").get(0).get("progressPercent").asInt()).isEqualTo(25);
        assertThat(s.get("categories").get(0).get("category").asText()).isEqualTo("Fiction");
        assertThat(s.get("categories").get(0).get("count").asInt()).isEqualTo(2);

        JsonNode months = s.get("completedPerMonth");
        assertThat(months).hasSize(12);
        assertThat(months.get(11).get("month").asText()).isEqualTo(YearMonth.now(clock).toString());
        assertThat(months.get(11).get("count").asInt()).isEqualTo(1);
        assertThat(months.get(0).get("count").asInt()).isZero();
    }

    @Test
    void pagesLast30DaysCountsOnlyRecentProgress() throws Exception {
        JsonNode b = book(ada, "totalPages", 500);
        progress(ada, b, 120);
        jdbc.update("update reading_progress set recorded_at = now() - interval '45 days' where book_id = ?::uuid",
                b.get("id").asText());
        progress(ada, b, 150);
        JsonNode s = getJson(ada, "/api/v1/books/stats");
        assertThat(s.get("pagesLast30Days").asInt()).isEqualTo(30);
    }

    @Test
    void anEmptyLibraryHasZerosNotErrors() throws Exception {
        api.get("/api/v1/books/stats", bob.access()).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBooks").value(0))
                .andExpect(jsonPath("$.totalPagesRead").value(0))
                .andExpect(jsonPath("$.averageRating").doesNotExist())
                .andExpect(jsonPath("$.readingNow.length()").value(0))
                .andExpect(jsonPath("$.completedPerMonth.length()").value(12));
    }

    // ---------- saved links ----------

    @Test
    void savedLinksAreValidatedDeduplicatedAndPrivate() throws Exception {
        JsonNode l = parse(api.post("/api/v1/reading-links", body("url", "  https://www.example.com/long-read?x=1  "), ada.access())
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        assertThat(l.get("url").asText()).isEqualTo("https://www.example.com/long-read?x=1");
        assertThat(l.get("host").asText()).isEqualTo("example.com");
        assertThat(l.get("title").asText()).isEqualTo("example.com"); // never fetched: defaults to the site name
        assertThat(l.get("read").asBoolean()).isFalse();

        for (String bad : List.of("javascript:alert(1)", "ftp://example.com/x", "example.com/no-scheme", "http://",
                "https://user:pass@example.com/", "/relative/path", "https://exa mple.com", "data:text/html,hi",
                "file:///etc/passwd")) {
            api.post("/api/v1/reading-links", body("url", bad), ada.access()).andExpect(status().isBadRequest());
        }
        api.post("/api/v1/reading-links", body("url", "https://www.example.com/long-read?x=1"), ada.access())
                .andExpect(status().isConflict());
        api.post("/api/v1/reading-links", body("url", "https://www.example.com/long-read?x=1"), bob.access())
                .andExpect(status().isCreated()); // another user may save the same URL

        String url = "/api/v1/reading-links/" + l.get("id").asText();
        JsonNode done = parse(api.json(HttpMethod.PUT, url, body("title", "Great essay", "note", "for the weekend", "read", true), ada.access())
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(done.get("read").asBoolean()).isTrue();
        assertThat(done.has("readAt")).isTrue();
        JsonNode unread = parse(api.json(HttpMethod.PUT, url, body("title", "Great essay", "read", false), ada.access())
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(unread.has("readAt")).isFalse();
        assertThat(unread.has("note")).isFalse();

        api.json(HttpMethod.PUT, url, body("title", "mine now"), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.DELETE, url, null, bob.access()).andExpect(status().isNotFound());
        assertThat(getJson(ada, "/api/v1/reading-links?q=essay").get("totalItems").asInt()).isEqualTo(1);
        assertThat(getJson(ada, "/api/v1/reading-links?read=true").get("totalItems").asInt()).isZero();
        api.json(HttpMethod.DELETE, url, null, ada.access()).andExpect(status().isNoContent());
        assertThat(getJson(ada, "/api/v1/reading-links").get("totalItems").asInt()).isZero();
    }

    // ---------- reading lists ----------

    List<String> titles(JsonNode listDetail) {
        return listDetail.get("books").findValuesAsText("title");
    }

    @Test
    void readingListsKeepAnOrderedSelectionOfMyOwnBooks() throws Exception {
        JsonNode a = book(ada, "title", "Alpha");
        JsonNode b = book(ada, "title", "Beta");
        JsonNode c = book(ada, "title", "Gamma");
        JsonNode bobsBook = book(bob, "title", "Bob's");

        JsonNode lst = parse(api.post("/api/v1/reading-lists", body("name", "  Summer  ", "description", "Beach reads"), ada.access())
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        String url = "/api/v1/reading-lists/" + lst.get("id").asText();
        assertThat(lst.get("name").asText()).isEqualTo("Summer");
        assertThat(lst.get("bookCount").asInt()).isZero();

        api.post("/api/v1/reading-lists", body("name", "summer"), ada.access()).andExpect(status().isConflict()); // unique ignoring case
        api.post("/api/v1/reading-lists", body("name", "Summer"), bob.access()).andExpect(status().isCreated());   // ...per user
        api.post("/api/v1/reading-lists", body("name", " "), ada.access()).andExpect(status().isBadRequest());

        for (JsonNode x : List.of(b, a, c)) {
            api.post(url + "/books", body("bookId", x.get("id").asText()), ada.access()).andExpect(status().isOk());
        }
        api.post(url + "/books", body("bookId", a.get("id").asText()), ada.access()).andExpect(status().isOk()); // twice is harmless
        assertThat(titles(getJson(ada, url))).containsExactly("Beta", "Alpha", "Gamma");

        api.post(url + "/books", body("bookId", bobsBook.get("id").asText()), ada.access()).andExpect(status().isNotFound());
        api.post(url + "/books", body("bookId", UUID.randomUUID().toString()), ada.access()).andExpect(status().isNotFound());
        api.post(url + "/books", body("bookId", a.get("id").asText()), bob.access()).andExpect(status().isNotFound());
        api.get(url, bob.access()).andExpect(status().isNotFound());

        // reorder: must be exactly the same books
        JsonNode reordered = parse(api.json(HttpMethod.PUT, url + "/books/order",
                        body("bookIds", List.of(c.get("id").asText(), b.get("id").asText(), a.get("id").asText())), ada.access())
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(titles(reordered)).containsExactly("Gamma", "Beta", "Alpha");
        api.json(HttpMethod.PUT, url + "/books/order",
                body("bookIds", List.of(c.get("id").asText(), b.get("id").asText())), ada.access())
                .andExpect(status().isBadRequest());
        api.json(HttpMethod.PUT, url + "/books/order",
                body("bookIds", List.of(c.get("id").asText(), b.get("id").asText(), bobsBook.get("id").asText())), ada.access())
                .andExpect(status().isBadRequest());

        // remove one; a book added back goes to the end
        JsonNode removed = parse(api.json(HttpMethod.DELETE, url + "/books/" + b.get("id").asText(), null, ada.access())
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(titles(removed)).containsExactly("Gamma", "Alpha");
        api.post(url + "/books", body("bookId", b.get("id").asText()), ada.access()).andExpect(status().isOk());
        assertThat(titles(getJson(ada, url))).containsExactly("Gamma", "Alpha", "Beta");

        JsonNode summaries = getJson(ada, "/api/v1/reading-lists");
        assertThat(summaries).hasSize(1);
        assertThat(summaries.get(0).get("bookCount").asInt()).isEqualTo(3);

        api.json(HttpMethod.PUT, url, body("name", "Winter", "description", ""), ada.access())
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Winter"));
        api.json(HttpMethod.DELETE, url, null, bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.DELETE, url, null, ada.access()).andExpect(status().isNoContent());
        api.get(bookUrl(a), ada.access()).andExpect(status().isOk()); // deleting a list never deletes books
    }

    // ---------- account deletion ----------

    @Test
    void deletingTheAccountRemovesTheWholeLibrary() throws Exception {
        String email = uniqueEmail();
        Session doomed = api.signUp(emails, email, "Doomed Reader");
        UUID userId = jdbc.queryForObject("select id from users where email = ?", UUID.class, email);
        String cover = uploadCover(doomed, "BOOK_COVER");
        JsonNode b = book(doomed, "title", "Mine", "totalPages", 10, "coverFileId", cover);
        progress(doomed, b, 5);
        api.post(bookUrl(b) + "/notes", body("type", "NOTE", "content", "n"), doomed.access());
        api.post("/api/v1/reading-links", body("url", "https://example.com/z"), doomed.access());
        JsonNode l = parse(api.post("/api/v1/reading-lists", body("name", "L"), doomed.access())
                .andReturn().getResponse().getContentAsString());
        api.post("/api/v1/reading-lists/" + l.get("id").asText() + "/books", body("bookId", b.get("id").asText()), doomed.access());
        JsonNode survivor = book(ada, "title", "Survivor");

        api.json(HttpMethod.DELETE, "/api/v1/users/me", Map.of("password", PASSWORD), doomed.access())
                .andExpect(status().isNoContent());

        for (String t : List.of("books", "reading_notes", "reading_progress", "saved_links", "reading_lists")) {
            assertThat(jdbc.queryForObject("select count(*) from " + t + " where owner_id = ?", Integer.class, userId))
                    .as(t).isZero();
        }
        assertThat(jdbc.queryForObject("select count(*) from reading_list_books where list_id = ?::uuid", Integer.class,
                l.get("id").asText())).isZero();
        assertThat(fileRowExists(cover)).isFalse();
        getBook(ada, survivor);
    }
}
