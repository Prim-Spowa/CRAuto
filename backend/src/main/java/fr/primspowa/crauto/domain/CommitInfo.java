package fr.primspowa.crauto.domain;

import java.time.Instant;

/** Un commit retenu pour le compte rendu. */
public record CommitInfo(String sha, Instant authoredAt, String authorEmail, String repository, String subject) {
}
