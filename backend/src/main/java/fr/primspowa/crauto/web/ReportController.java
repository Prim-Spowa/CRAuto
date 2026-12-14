package fr.primspowa.crauto.web;

import fr.primspowa.crauto.model.Line;
import fr.primspowa.crauto.model.Report;
import fr.primspowa.crauto.service.ReportService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    public record GenerateRequest(@NotNull Long clientId, @NotNull YearMonth month) {
    }

    public record LineRequest(
            @NotNull LocalDate date,
            @NotNull @Size(max = 80) String ticket,
            @NotBlank @Size(max = 500) String description,
            @NotNull @DecimalMin("0.01") @DecimalMax("1.00") @Digits(integer = 1, fraction = 2) BigDecimal days) {
    }

    public record StatusRequest(@NotNull Report.Status status) {
    }

    public record LineView(Long id, LocalDate date, String ticket, String description, int commits, BigDecimal days, boolean manual) {
        static LineView of(Line l) {
            return new LineView(l.getId(), l.getDate(), l.getTicket(), l.getDescription(), l.getCommits(), l.getDays(), l.isManual());
        }
    }

    public record ReportView(Long id, Long clientId, String month, Report.Status status, BigDecimal total,
                             List<LineView> lines, Map<LocalDate, BigDecimal> conflicts) {
    }

    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    @GetMapping
    public ReportView find(@RequestParam Long clientId, @RequestParam YearMonth month) {
        return view(service.find(clientId, month));
    }

    @PostMapping
    public ReportView generate(@Valid @RequestBody GenerateRequest request) {
        return view(service.generate(request.clientId(), request.month()));
    }

    @PostMapping("/{id}/lines")
    public ReportView addLine(@PathVariable Long id, @Valid @RequestBody LineRequest r) {
        return view(service.addLine(id, r.date(), r.ticket().strip(), r.description().strip(), r.days()));
    }

    @PutMapping("/{id}/lines/{lineId}")
    public ReportView editLine(@PathVariable Long id, @PathVariable Long lineId, @Valid @RequestBody LineRequest r) {
        return view(service.editLine(id, lineId, r.date(), r.ticket().strip(), r.description().strip(), r.days()));
    }

    @DeleteMapping("/{id}/lines/{lineId}")
    public ReportView deleteLine(@PathVariable Long id, @PathVariable Long lineId) {
        return view(service.deleteLine(id, lineId));
    }

    @PutMapping("/{id}/status")
    public ReportView status(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        return view(service.setStatus(id, request.status()));
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable Long id) {
        Report report = service.get(id);
        byte[] content = service.pdf(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("CRA-" + report.getMonth() + ".pdf").build().toString())
                .body(content);
    }

    private ReportView view(Report report) {
        BigDecimal total = report.getLines().stream().map(Line::getDays).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new ReportView(report.getId(), report.getClient().getId(), report.getMonth(), report.getStatus(), total,
                report.getLines().stream().map(LineView::of).toList(), service.conflicts(report));
    }
}
