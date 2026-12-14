package fr.primspowa.crauto.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;

import java.util.LinkedHashSet;
import java.util.Set;

@Entity
public class Client {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    /** Adresses d'auteur Git, séparées par des virgules. */
    private String authorEmails;

    private String ticketPattern;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "client_repository", joinColumns = @JoinColumn(name = "client_id"))
    @Column(name = "path")
    private Set<String> repositories = new LinkedHashSet<>();

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getAuthorEmails() { return authorEmails; }
    public String getTicketPattern() { return ticketPattern; }
    public Set<String> getRepositories() { return repositories; }

    public void update(String name, String authorEmails, String ticketPattern, Set<String> repositories) {
        this.name = name;
        this.authorEmails = authorEmails;
        this.ticketPattern = ticketPattern;
        this.repositories.clear();
        this.repositories.addAll(repositories);
    }
}
