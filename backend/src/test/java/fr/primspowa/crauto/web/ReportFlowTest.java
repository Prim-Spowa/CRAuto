package fr.primspowa.crauto.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.lib.PersonIdent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Date;
import java.util.Map;
import java.util.TimeZone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Parcours complet contre un vrai PostgreSQL (voir docker-compose.yml). */
@SpringBootTest
@AutoConfigureMockMvc
class ReportFlowTest {

    @TempDir
    static Path root;

    @DynamicPropertySource
    static void reposRoot(DynamicPropertyRegistry registry) {
        registry.add("crauto.repos-root", () -> root.toString());
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void clean() {
        jdbc.execute("delete from client");
    }

    private JsonNode call(MockHttpServletRequestBuilder request, Object body, int expected) throws Exception {
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        ResultActions result = mvc.perform(request).andExpect(status().is(expected));
        String text = result.andReturn().getResponse().getContentAsString();
        return text.isEmpty() ? null : json.readTree(text);
    }

    private long client(String name) throws Exception {
        return call(post("/api/clients"), Map.of("name", name, "authorEmails", "moi@exemple.fr",
                "repositories", new String[]{"depot"}), 201).get("id").asLong();
    }

    @Test
    void generatesEditsValidatesAndExports() throws Exception {
        if (!root.resolve("depot/.git").toFile().exists()) {
            try (Git git = Git.init().setDirectory(root.resolve("depot").toFile()).call()) {
                PersonIdent me = new PersonIdent("Moi", "moi@exemple.fr",
                        Date.from(Instant.parse("2026-11-03T09:00:00Z")), TimeZone.getTimeZone(ZoneId.of("UTC")));
                git.commit().setAuthor(me).setCommitter(me).setSign(false).setAllowEmpty(true)
                        .setMessage("feat: ABC-1 écran de liste").call();
            }
        }
        long id = client("Acme");
        JsonNode report = call(post("/api/reports"), Map.of("clientId", id, "month", "2026-11"), 200);
        assertEquals(1, report.get("lines").size());
        assertEquals("ABC-1", report.get("lines").get(0).get("ticket").asText());
        long reportId = report.get("id").asLong();
        assertEquals(reportId, call(get("/api/reports?clientId=" + id + "&month=2026-11"), null, 200).get("id").asLong());
        long lineId = report.get("lines").get(0).get("id").asLong();

        // Une correction survit à la régénération, sans doublon.
        Map<String, Object> half = Map.of("date", "2026-11-03", "ticket", "ABC-1", "description", "Liste", "days", 0.5);
        call(put("/api/reports/" + reportId + "/lines/" + lineId), half, 200);
        report = call(post("/api/reports"), Map.of("clientId", id, "month", "2026-11"), 200);
        assertEquals(1, report.get("lines").size());
        assertEquals("Liste", report.get("lines").get(0).get("description").asText());

        report = call(post("/api/reports/" + reportId + "/lines"),
                Map.of("date", "2026-11-04", "ticket", "", "description", "Réunion", "days", 1), 200);
        assertEquals(1.5, report.get("total").asDouble());
        call(post("/api/reports/" + reportId + "/lines"),
                Map.of("date", "2026-12-04", "ticket", "", "description", "Hors mois", "days", 1), 400);

        call(get("/api/reports/" + reportId + "/pdf"), null, 409);
        call(put("/api/reports/" + reportId + "/status"), Map.of("status", "VALIDATED"), 200);
        call(delete("/api/reports/" + reportId + "/lines/" + lineId), null, 409);
        mvc.perform(get("/api/reports/" + reportId + "/pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));

        // Le même jour chez un second client est signalé.
        long other = client("Beta");
        report = call(post("/api/reports"), Map.of("clientId", other, "month", "2026-11"), 200);
        assertEquals(1.5, report.get("conflicts").get("2026-11-03").asDouble());
    }

    @Test
    void refusesARepositoryOutsideTheRootAndAForeignHost() throws Exception {
        call(post("/api/clients"), Map.of("name", "X", "authorEmails", "a@b.fr", "repositories", new String[]{"../.."}), 400);
        mvc.perform(get("/api/clients").with(r -> { r.setServerName("attaquant.example"); return r; }))
                .andExpect(status().isForbidden());
    }
}
