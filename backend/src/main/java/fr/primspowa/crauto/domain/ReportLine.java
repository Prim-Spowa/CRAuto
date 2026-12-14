package fr.primspowa.crauto.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Une ligne proposée : le temps passé sur un ticket un jour donné. */
public record ReportLine(LocalDate date, String ticket, String description, int commits, BigDecimal days) {
}
