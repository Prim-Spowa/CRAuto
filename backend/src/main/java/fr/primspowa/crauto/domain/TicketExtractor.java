package fr.primspowa.crauto.domain;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/** Repère la référence de ticket (ABC-12, #34…) dans le titre d'un commit. */
public final class TicketExtractor {

    public static final String DEFAULT_PATTERN = "[A-Z][A-Z0-9]+-\\d+|#\\d+";

    private final Pattern pattern;

    public TicketExtractor(String regex) {
        String source = regex == null || regex.isBlank() ? DEFAULT_PATTERN : regex;
        try {
            this.pattern = Pattern.compile(source);
        } catch (PatternSyntaxException e) {
            throw new IllegalArgumentException("Format de ticket invalide : " + source);
        }
    }

    /** @return le premier ticket trouvé, ou une chaîne vide */
    public String extract(String subject) {
        Matcher matcher = pattern.matcher(subject);
        return matcher.find() ? matcher.group() : "";
    }
}
