package fr.primspowa.crauto.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportGeneratorTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    private static final YearMonth NOVEMBER = YearMonth.of(2026, 11);

    private static CommitInfo commit(String sha, String instant, String subject) {
        return new CommitInfo(sha, Instant.parse(instant), "a@b.fr", "depot", subject);
    }

    private static List<ReportLine> generate(CommitInfo... commits) {
        return ReportGenerator.generate(List.of(commits), NOVEMBER, PARIS, new TicketExtractor(null));
    }

    @Test
    void splitsADayBetweenTicketsAndKeepsExactlyOneDay() {
        List<ReportLine> lines = generate(
                commit("1", "2026-11-03T09:00:00Z", "feat: ABC-1 écran de liste"),
                commit("2", "2026-11-03T10:00:00Z", "fix: ABC-2 corrige le tri"),
                commit("3", "2026-11-03T11:00:00Z", "ABC-3 : ajoute les tests"));
        assertEquals(List.of("ABC-1", "ABC-2", "ABC-3"), lines.stream().map(ReportLine::ticket).toList());
        assertEquals(new BigDecimal("1.00"), lines.stream().map(ReportLine::days).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    @Test
    void weighsTicketsByCommitCount() {
        assertEquals(List.of(67, 33), ReportGenerator.splitDay(List.of(2, 1)));
        assertEquals(List.of(100), ReportGenerator.splitDay(List.of(7)));
    }

    @Test
    void countsDuplicatedCommitsOnce() {
        CommitInfo same = commit("1", "2026-11-03T09:00:00Z", "ajout");
        assertEquals(1, generate(same, same).get(0).commits());
    }

    @Test
    void usesTheLocalDayToDecideTheMonth() {
        // 23 h 30 UTC le 31 octobre, c'est déjà le 1er novembre à Paris.
        List<ReportLine> lines = generate(
                commit("1", "2026-10-31T23:30:00Z", "a"),
                commit("2", "2026-11-30T23:30:00Z", "b"));
        assertEquals(List.of(LocalDate.of(2026, 11, 1)), lines.stream().map(ReportLine::date).toList());
    }

    @Test
    void buildsAReadableDraft() {
        assertEquals("Écran de liste ; Tri", DraftBuilder.build(
                List.of("feat(ui): [ABC-1] écran de liste", "fix: tri (ABC-1)", "ABC-1: écran de liste"), "ABC-1"));
        assertEquals("Développement", DraftBuilder.build(List.of("ABC-1"), "ABC-1"));
        assertEquals("ABC-12 suite", DraftBuilder.build(List.of("ABC-12 suite"), "ABC-1"));
        assertTrue(DraftBuilder.build(List.of("x".repeat(500)), "").length() <= DraftBuilder.MAX_LENGTH);
    }

    @Test
    void rejectsAnInvalidTicketPattern() {
        assertThrows(IllegalArgumentException.class, () -> new TicketExtractor("("));
    }

    @Test
    void reportsDaysBilledMoreThanOnce() {
        LocalDate day = LocalDate.of(2026, 11, 3);
        var conflicts = DayConflicts.find(List.of(
                new DayConflicts.Entry(day, BigDecimal.ONE),
                new DayConflicts.Entry(day, new BigDecimal("0.50")),
                new DayConflicts.Entry(day.plusDays(1), BigDecimal.ONE)));
        assertEquals(java.util.Set.of(day), conflicts.keySet());
        assertEquals(new BigDecimal("1.50"), conflicts.get(day));
    }
}
