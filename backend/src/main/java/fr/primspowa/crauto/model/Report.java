package fr.primspowa.crauto.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.util.ArrayList;
import java.util.List;

@Entity
public class Report {

    public enum Status { DRAFT, VALIDATED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Client client;

    /** Mois au format AAAA-MM. */
    private String month;

    @Enumerated(EnumType.STRING)
    private Status status = Status.DRAFT;

    @OneToMany(mappedBy = "report", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("date, ticket, id")
    private List<Line> lines = new ArrayList<>();

    protected Report() {
    }

    public Report(Client client, String month) {
        this.client = client;
        this.month = month;
    }

    public Long getId() { return id; }
    public Client getClient() { return client; }
    public String getMonth() { return month; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public List<Line> getLines() { return lines; }
}
