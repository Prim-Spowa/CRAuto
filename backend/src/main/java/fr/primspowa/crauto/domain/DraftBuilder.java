package fr.primspowa.crauto.domain;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/** Rédige le brouillon d'une ligne à partir des titres de commits. */
public final class DraftBuilder {

    static final int MAX_LENGTH = 300;

    /** Préfixe Conventional Commits : « feat(api)!: ». */
    private static final Pattern PREFIX = Pattern.compile(
            "^(feat|fix|chore|docs|style|refactor|perf|test|build|ci|revert)(\\([^)]*\\))?!?:\\s*", Pattern.CASE_INSENSITIVE);

    private DraftBuilder() {
    }

    public static String build(List<String> subjects, String ticket) {
        Set<String> parts = new LinkedHashSet<>();
        for (String subject : subjects) {
            String text = PREFIX.matcher(subject.strip()).replaceFirst("");
            if (!ticket.isEmpty()) {
                text = text.replaceAll("[\\[(]?" + Pattern.quote(ticket) + "(?![0-9A-Za-z])[\\])]?", "");
            }
            text = text.replaceAll("^[\\s:\\-–—]+", "").replaceAll("\\s{2,}", " ").strip();
            if (!text.isEmpty()) {
                parts.add(Character.toUpperCase(text.charAt(0)) + text.substring(1));
            }
        }
        String draft = parts.isEmpty() ? "Développement" : String.join(" ; ", parts);
        return draft.length() <= MAX_LENGTH ? draft : draft.substring(0, MAX_LENGTH - 1).stripTrailing() + "…";
    }
}
