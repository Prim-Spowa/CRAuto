package fr.primspowa.crauto.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Transforme des commits en lignes de compte rendu. Chaque jour avec au moins un commit
 * vaut une journée, répartie entre les tickets selon leur nombre de commits.
 */
public final class ReportGenerator {

    private ReportGenerator() {
    }

    public static List<ReportLine> generate(List<CommitInfo> commits, YearMonth month, ZoneId zone, TicketExtractor tickets) {
        // Un même commit peut être présent dans plusieurs clones : on le compte une fois.
        Map<String, CommitInfo> unique = new LinkedHashMap<>();
        commits.stream()
                .sorted(Comparator.comparing(CommitInfo::authoredAt).thenComparing(CommitInfo::sha))
                .forEach(c -> unique.putIfAbsent(c.sha(), c));

        Map<LocalDate, Map<String, List<String>>> byDay = new TreeMap<>();
        for (CommitInfo commit : unique.values()) {
            LocalDate day = commit.authoredAt().atZone(zone).toLocalDate();
            if (!YearMonth.from(day).equals(month)) {
                continue;
            }
            byDay.computeIfAbsent(day, d -> new TreeMap<>())
                    .computeIfAbsent(tickets.extract(commit.subject()), t -> new ArrayList<>())
                    .add(commit.subject());
        }

        List<ReportLine> lines = new ArrayList<>();
        byDay.forEach((day, groups) -> {
            List<Integer> shares = splitDay(groups.values().stream().map(List::size).collect(Collectors.toList()));
            int index = 0;
            for (Map.Entry<String, List<String>> group : groups.entrySet()) {
                lines.add(new ReportLine(day, group.getKey(), DraftBuilder.build(group.getValue(), group.getKey()),
                        group.getValue().size(), BigDecimal.valueOf(shares.get(index++), 2)));
            }
        });
        return lines;
    }

    /**
     * Répartit 100 centièmes de jour au prorata des poids (méthode du plus fort reste),
     * pour que la somme d'une journée fasse toujours exactement 1,00.
     */
    static List<Integer> splitDay(List<Integer> weights) {
        int total = weights.stream().mapToInt(Integer::intValue).sum();
        List<Integer> shares = new ArrayList<>(weights.stream().map(w -> w * 100 / total).toList());
        int missing = 100 - shares.stream().mapToInt(Integer::intValue).sum();
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < weights.size(); i++) {
            order.add(i);
        }
        order.sort(Comparator.comparingInt((Integer i) -> weights.get(i) * 100 % total).reversed());
        for (int i = 0; i < missing; i++) {
            int target = order.get(i);
            shares.set(target, shares.get(target) + 1);
        }
        return shares;
    }
}
