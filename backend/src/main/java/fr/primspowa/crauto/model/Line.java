package fr.primspowa.crauto.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "report_line")
public class Line {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Report report;

    @Column(name = "work_date")
    private LocalDate date;

    private String ticket;
    private String description;
    private int commits;

    @Column(precision = 4, scale = 2)
    private BigDecimal days;

    /** Saisie à la main : conservée quand on régénère le brouillon. */
    private boolean manual;

    protected Line() {
    }

    public Line(Report report, LocalDate date, String ticket, String description, int commits, BigDecimal days, boolean manual) {
        this.report = report;
        this.commits = commits;
        this.manual = manual;
        update(date, ticket, description, days);
    }

    /** Une ligne corrigée devient manuelle, pour qu'une régénération ne l'écrase pas. */
    public void edit(LocalDate date, String ticket, String description, BigDecimal days) {
        update(date, ticket, description, days);
        this.manual = true;
    }

    private void update(LocalDate date, String ticket, String description, BigDecimal days) {
        this.date = date;
        this.ticket = ticket;
        this.description = description;
        this.days = days;
    }

    public Long getId() { return id; }
    public LocalDate getDate() { return date; }
    public String getTicket() { return ticket; }
    public String getDescription() { return description; }
    public int getCommits() { return commits; }
    public BigDecimal getDays() { return days; }
    public boolean isManual() { return manual; }
}
