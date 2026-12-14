package fr.primspowa.crauto.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Signale les jours où le total facturé, tous clients confondus, dépasse une journée. */
public final class DayConflicts {

    public record Entry(LocalDate date, BigDecimal days) {
    }

    private DayConflicts() {
    }

    public static Map<LocalDate, BigDecimal> find(List<Entry> entries) {
        Map<LocalDate, BigDecimal> totals = new TreeMap<>();
        entries.forEach(e -> totals.merge(e.date(), e.days(), BigDecimal::add));
        totals.values().removeIf(total -> total.compareTo(BigDecimal.ONE) <= 0);
        return totals;
    }
}
