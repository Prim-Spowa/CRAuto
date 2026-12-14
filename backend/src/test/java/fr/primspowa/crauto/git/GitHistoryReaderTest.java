package fr.primspowa.crauto.git;

import fr.primspowa.crauto.domain.CommitInfo;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.lib.PersonIdent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.TimeZone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GitHistoryReaderTest {

    @TempDir
    Path root;

    private static void commit(Git git, String email, String instant, String message) throws Exception {
        PersonIdent who = new PersonIdent("Dev", email, Date.from(Instant.parse(instant)),
                TimeZone.getTimeZone(ZoneId.of("UTC")));
        git.commit().setAuthor(who).setCommitter(who).setSign(false).setAllowEmpty(true).setMessage(message).call();
    }

    @Test
    void readsMyCommitsFromAllBranchesWithinThePeriod() throws Exception {
        try (Git git = Git.init().setDirectory(root.resolve("client").toFile()).setInitialBranch("main").call()) {
            commit(git, "moi@exemple.fr", "2026-10-31T10:00:00Z", "avant la période");
            commit(git, "Moi@Exemple.fr", "2026-11-02T10:00:00Z", "sur main");
            commit(git, "collegue@exemple.fr", "2026-11-03T10:00:00Z", "pas à moi");
            git.checkout().setCreateBranch(true).setName("feature").call();
            commit(git, "moi@exemple.fr", "2026-11-04T10:00:00Z", "sur une branche");
            git.checkout().setName("main").call();
        }
        List<CommitInfo> commits = new GitHistoryReader(root).read("client", Set.of("moi@exemple.fr"),
                Instant.parse("2026-11-01T00:00:00Z"), Instant.parse("2026-12-01T00:00:00Z"));
        assertEquals(Set.of("sur main", "sur une branche"),
                Set.copyOf(commits.stream().map(CommitInfo::subject).toList()));
    }

    @Test
    void refusesPathsOutsideTheRootAndNonRepositories() throws Exception {
        GitHistoryReader reader = new GitHistoryReader(root);
        Files.createDirectory(root.resolve("vide"));
        assertThrows(IllegalArgumentException.class, () -> reader.resolve(".."));
        assertThrows(IllegalArgumentException.class, () -> reader.resolve("/etc"));
        assertThrows(IllegalArgumentException.class, () -> reader.resolve("vide"));
        assertThrows(IllegalArgumentException.class, () -> reader.resolve("absent"));
    }
}
