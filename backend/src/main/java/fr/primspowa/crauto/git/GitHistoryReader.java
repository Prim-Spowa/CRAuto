package fr.primspowa.crauto.git;

import fr.primspowa.crauto.domain.CommitInfo;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.lib.PersonIdent;
import org.eclipse.jgit.lib.Ref;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.revwalk.RevWalk;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** Lit l'historique d'un dépôt Git local, sans jamais le modifier. */
public class GitHistoryReader {

    private final Path root;

    /** @param root seul les dépôts situés sous ce dossier peuvent être lus */
    public GitHistoryReader(Path root) {
        this.root = root.toAbsolutePath().normalize();
    }

    /** Vérifie que le chemin désigne un dépôt Git situé sous la racine autorisée. */
    public Path resolve(String path) {
        Path requested = root.resolve(path).normalize();
        try {
            // toRealPath suit les liens symboliques : un lien ne permet pas de sortir de la racine.
            Path real = requested.toRealPath();
            if (!real.startsWith(root.toRealPath())) {
                throw new IllegalArgumentException("Le dépôt doit être situé sous " + root);
            }
            if (!Files.exists(real.resolve(".git")) && !Files.exists(real.resolve("HEAD"))) {
                throw new IllegalArgumentException("Aucun dépôt Git dans " + real);
            }
            return real;
        } catch (IOException e) {
            throw new IllegalArgumentException("Dossier introuvable : " + requested);
        }
    }

    /**
     * Commits de toutes les branches écrits par l'une des adresses, entre {@code from}
     * (inclus) et {@code to} (exclu). Les commits de fusion sont ignorés.
     */
    public List<CommitInfo> read(String path, Set<String> authorEmails, Instant from, Instant to) {
        Path directory = resolve(path);
        Set<String> wanted = authorEmails.stream().map(e -> e.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
        String name = directory.getFileName().toString();
        try (Git git = Git.open(directory.toFile()); RevWalk walk = new RevWalk(git.getRepository())) {
            for (Ref ref : git.getRepository().getRefDatabase().getRefs()) {
                Ref peeled = git.getRepository().getRefDatabase().peel(ref);
                var id = peeled.getPeeledObjectId() != null ? peeled.getPeeledObjectId() : peeled.getObjectId();
                if (id != null && walk.parseAny(id) instanceof RevCommit commit) {
                    walk.markStart(commit);
                }
            }
            List<CommitInfo> commits = new ArrayList<>();
            for (RevCommit commit : walk) {
                if (commit.getParentCount() > 1) {
                    continue;
                }
                // Date d'écriture et non de commit : un rebase ne déplace pas le travail.
                PersonIdent author = commit.getAuthorIdent();
                Instant when = author.getWhen().toInstant();
                String email = author.getEmailAddress().toLowerCase(Locale.ROOT);
                if (wanted.contains(email) && !when.isBefore(from) && when.isBefore(to)) {
                    commits.add(new CommitInfo(commit.getName(), when, email, name, commit.getShortMessage()));
                }
            }
            return commits;
        } catch (IOException e) {
            throw new IllegalStateException("Lecture impossible de " + directory + " : " + e.getMessage(), e);
        }
    }
}
