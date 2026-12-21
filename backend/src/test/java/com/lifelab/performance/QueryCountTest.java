package com.lifelab.performance;

import static com.lifelab.support.AuthTestSupport.uniqueEmail;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lifelab.support.AbstractIntegrationTest;
import com.lifelab.support.AuthTestSupport;
import com.lifelab.support.AuthTestSupport.Session;
import com.lifelab.support.CapturingEmailService;
import jakarta.persistence.EntityManagerFactory;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;

/**
 * Guards against N+1 queries: the number of SQL statements behind a list must not grow with the number of items in it.
 * Each list is read for a person with 2 items and for a person with 14, and the two counts must be equal.
 */
@TestPropertySource(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
class QueryCountTest extends AbstractIntegrationTest {

    private static final int FEW = 2;
    private static final int MANY = 14;

    @Autowired
    CapturingEmailService emails;
    @Autowired
    EntityManagerFactory emf;

    final ObjectMapper json = new ObjectMapper();
    final String today = LocalDate.now().toString();

    record Case(String name, String createPath, IntFunction<Map<String, Object>> body, String listPath) {
    }

    static Map<String, Object> of(Object... kv) {
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    List<Case> cases() {
        return List.of(
                new Case("articles", "/api/v1/posts", i -> of("kind", "ARTICLE", "title", "Item " + i, "content", "Some words " + i), "/api/v1/posts?size=50"),
                new Case("journal posts", "/api/v1/posts", i -> of("kind", "JOURNAL", "title", "Diary " + i, "content", "Private " + i), "/api/v1/posts?kind=JOURNAL&size=50"),
                new Case("books", "/api/v1/books", i -> of("title", "Book " + i, "author", "Author " + i), "/api/v1/books?size=50"),
                new Case("saved links", "/api/v1/reading-links", i -> of("url", "https://example.com/" + i, "title", "Link " + i), "/api/v1/reading-links?size=50"),
                new Case("projects", "/api/v1/projects", i -> of("title", "Project " + i), "/api/v1/projects?size=50"),
                new Case("experiences", "/api/v1/experiences", i -> of("title", "Trip " + i, "location", "Place " + i), "/api/v1/experiences?size=50"),
                new Case("goals", "/api/v1/goals", i -> of("title", "Goal " + i), "/api/v1/goals?size=50"),
                new Case("habits", "/api/v1/habits", i -> of("name", "Habit " + i, "targetPerWeek", 3), "/api/v1/habits?today=" + today),
                new Case("grow journal", "/api/v1/journal", i -> of("kind", "REFLECTION", "content", "Thought " + i, "entryDate", today), "/api/v1/journal?size=50"),
                new Case("ideas", "/api/v1/ideas", i -> of("title", "Idea " + i), "/api/v1/ideas?size=50"));
    }

    long statementsFor(Session s, String path) throws Exception {
        Statistics stats = emf.unwrap(SessionFactory.class).getStatistics();
        api().get(path, s.access()).andExpect(status().isOk()); // warm up (caches, first-use work)
        stats.clear();
        String body = api().get(path, s.access()).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(body).isNotBlank();
        return stats.getPrepareStatementCount();
    }

    AuthTestSupport api() {
        return new AuthTestSupport(mockMvc);
    }

    Session person(String name) throws Exception {
        return api().signUp(emails, uniqueEmail(), name);
    }

    @Test
    void listsDoNotRunMoreQueriesWhenTheyHoldMoreItems() throws Exception {
        Session few = person("Few Items");
        Session many = person("Many Items");
        List<String> problems = new ArrayList<>();
        for (Case c : cases()) {
            for (int i = 0; i < FEW; i++) {
                api().post(c.createPath(), c.body().apply(i), few.access()).andExpect(status().isCreated());
            }
            for (int i = 0; i < MANY; i++) {
                api().post(c.createPath(), c.body().apply(i), many.access()).andExpect(status().isCreated());
            }
        }
        for (Case c : cases()) {
            long small = statementsFor(few, c.listPath());
            long large = statementsFor(many, c.listPath());
            System.out.printf("QUERIES %-14s %d items: %d statements, %d items: %d statements%n", c.name(), FEW, small, MANY, large);
            if (small != large) {
                problems.add(c.name() + ": " + small + " statements for " + FEW + " items, " + large + " for " + MANY);
            }
        }
        assertThat(problems).as("lists whose query count grows with their size").isEmpty();
    }

    @Test
    void theCrossModuleViewsDoNotGrowEitherAndStayFewQueries() throws Exception {
        Session few = person("Few Mixed");
        Session many = person("Many Mixed");
        List<String> problems = new ArrayList<>();
        for (Case c : cases()) {
            for (int i = 0; i < FEW; i++) {
                api().post(c.createPath(), c.body().apply(i), few.access()).andExpect(status().isCreated());
            }
            for (int i = 0; i < MANY; i++) {
                api().post(c.createPath(), c.body().apply(i), many.access()).andExpect(status().isCreated());
            }
        }
        for (String path : List.of("/api/v1/stats", "/api/v1/search?q=item&size=50", "/api/v1/search?q=th&size=50", "/api/v1/journey?size=50",
                "/api/v1/grow/overview?today=" + today, "/api/v1/journey/recap?year=" + LocalDate.now().getYear())) {
            long small = statementsFor(few, path);
            long large = statementsFor(many, path);
            System.out.printf("QUERIES %-48s %d vs %d statements%n", path, small, large);
            if (small != large) {
                problems.add(path + ": " + small + " vs " + large);
            }
            assertThat(large).as(path + " should need a bounded number of statements").isLessThan(80);
        }
        assertThat(problems).as("views whose query count grows with the data").isEmpty();
    }
}
