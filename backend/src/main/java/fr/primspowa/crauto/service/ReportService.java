package fr.primspowa.crauto.service;

import fr.primspowa.crauto.domain.CommitInfo;
import fr.primspowa.crauto.domain.DayConflicts;
import fr.primspowa.crauto.domain.ReportGenerator;
import fr.primspowa.crauto.domain.TicketExtractor;
import fr.primspowa.crauto.git.GitHistoryReader;
import fr.primspowa.crauto.model.Client;
import fr.primspowa.crauto.model.Line;
import fr.primspowa.crauto.model.Report;
import fr.primspowa.crauto.pdf.PdfExporter;
import fr.primspowa.crauto.repo.ClientRepository;
import fr.primspowa.crauto.repo.ReportRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class ReportService {

    private final ClientRepository clients;
    private final ReportRepository reports;
    private final GitHistoryReader git;
    private final PdfExporter pdf;
    private final ZoneId zone;

    public ReportService(ClientRepository clients, ReportRepository reports, GitHistoryReader git, PdfExporter pdf, ZoneId zone) {
        this.clients = clients;
        this.reports = reports;
        this.git = git;
        this.pdf = pdf;
        this.zone = zone;
    }

    @Transactional(readOnly = true)
    public Report find(Long clientId, YearMonth month) {
        return reports.findByClientIdAndMonth(clientId, month.toString())
                .orElseThrow(() -> new NotFoundException("Aucun compte rendu pour ce mois"));
    }

    @Transactional(readOnly = true)
    public Report get(Long id) {
        return reports.findById(id).orElseThrow(() -> new NotFoundException("Compte rendu introuvable"));
    }

    /** Crée ou refait le brouillon depuis Git. Les lignes saisies ou corrigées sont conservées. */
    public Report generate(Long clientId, YearMonth month) {
        Client client = clients.findById(clientId).orElseThrow(() -> new NotFoundException("Client introuvable"));
        Report report = reports.findByClientIdAndMonth(clientId, month.toString())
                .orElseGet(() -> new Report(client, month.toString()));
        requireDraft(report);

        Set<String> emails = Arrays.stream(client.getAuthorEmails().split(","))
                .map(String::strip).filter(e -> !e.isEmpty()).collect(Collectors.toSet());
        var from = month.atDay(1).atStartOfDay(zone).toInstant();
        var to = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant();
        List<CommitInfo> commits = new ArrayList<>();
        for (String path : client.getRepositories()) {
            commits.addAll(git.read(path, emails, from, to));
        }

        report.getLines().removeIf(line -> !line.isManual());
        // Un jour et un ticket déjà corrigés à la main ne sont pas proposés une seconde fois.
        Set<String> kept = report.getLines().stream().map(l -> l.getDate() + "|" + l.getTicket()).collect(Collectors.toSet());
        ReportGenerator.generate(commits, month, zone, new TicketExtractor(client.getTicketPattern())).stream()
                .filter(l -> !kept.contains(l.date() + "|" + l.ticket()))
                .forEach(l -> report.getLines().add(new Line(report, l.date(), truncate(l.ticket(), 80),
                        l.description(), l.commits(), l.days(), false)));
        return reports.save(report);
    }

    private static String truncate(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }

    public Report addLine(Long reportId, LocalDate date, String ticket, String description, BigDecimal days) {
        Report report = draftContaining(reportId, date);
        report.getLines().add(new Line(report, date, ticket, description, 0, days, true));
        return reports.saveAndFlush(report);
    }

    public Report editLine(Long reportId, Long lineId, LocalDate date, String ticket, String description, BigDecimal days) {
        Report report = draftContaining(reportId, date);
        line(report, lineId).edit(date, ticket, description, days);
        return report;
    }

    public Report deleteLine(Long reportId, Long lineId) {
        Report report = get(reportId);
        requireDraft(report);
        report.getLines().remove(line(report, lineId));
        return report;
    }

    public Report setStatus(Long reportId, Report.Status status) {
        Report report = get(reportId);
        report.setStatus(status);
        return report;
    }

    /** Jours de ce compte rendu facturés plus d'une fois, tous clients confondus. */
    @Transactional(readOnly = true)
    public Map<LocalDate, BigDecimal> conflicts(Report report) {
        Set<LocalDate> mine = report.getLines().stream().map(Line::getDate).collect(Collectors.toSet());
        var entries = reports.findByMonth(report.getMonth()).stream()
                .flatMap(r -> r.getLines().stream())
                .filter(l -> mine.contains(l.getDate()))
                .map(l -> new DayConflicts.Entry(l.getDate(), l.getDays()))
                .toList();
        return DayConflicts.find(entries);
    }

    @Transactional(readOnly = true)
    public byte[] pdf(Long reportId) {
        Report report = get(reportId);
        if (report.getStatus() != Report.Status.VALIDATED) {
            throw new IllegalStateException("Validez le compte rendu avant de l'exporter");
        }
        return pdf.export(report.getClient().getName(), YearMonth.parse(report.getMonth()), report.getLines().stream()
                .map(l -> new PdfExporter.Row(l.getDate(), l.getTicket(), l.getDescription(), l.getDays()))
                .toList());
    }

    private Report draftContaining(Long reportId, LocalDate date) {
        Report report = get(reportId);
        requireDraft(report);
        if (!YearMonth.from(date).toString().equals(report.getMonth())) {
            throw new IllegalArgumentException("La date doit être dans le mois " + report.getMonth());
        }
        return report;
    }

    private static void requireDraft(Report report) {
        if (report.getStatus() == Report.Status.VALIDATED) {
            throw new IllegalStateException("Compte rendu validé : repassez-le en brouillon pour le modifier");
        }
    }

    private static Line line(Report report, Long lineId) {
        return report.getLines().stream().filter(l -> l.getId().equals(lineId)).findFirst()
                .orElseThrow(() -> new NotFoundException("Ligne introuvable"));
    }
}
