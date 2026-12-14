package fr.primspowa.crauto.web;

import fr.primspowa.crauto.domain.TicketExtractor;
import fr.primspowa.crauto.git.GitHistoryReader;
import fr.primspowa.crauto.model.Client;
import fr.primspowa.crauto.repo.ClientRepository;
import fr.primspowa.crauto.service.NotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/clients")
public class ClientController {

    public record ClientRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 500) String authorEmails,
            @Size(max = 200) String ticketPattern,
            @NotEmpty Set<@NotBlank @Size(max = 500) String> repositories) {
    }

    public record ClientView(Long id, String name, String authorEmails, String ticketPattern, List<String> repositories) {
        static ClientView of(Client c) {
            return new ClientView(c.getId(), c.getName(), c.getAuthorEmails(), c.getTicketPattern(), List.copyOf(c.getRepositories()));
        }
    }

    private final ClientRepository clients;
    private final GitHistoryReader git;

    public ClientController(ClientRepository clients, GitHistoryReader git) {
        this.clients = clients;
        this.git = git;
    }

    @GetMapping
    public List<ClientView> list() {
        return clients.findAll(Sort.by("name")).stream().map(ClientView::of).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClientView create(@Valid @RequestBody ClientRequest request) {
        return save(new Client(), request);
    }

    @PutMapping("/{id}")
    public ClientView update(@PathVariable Long id, @Valid @RequestBody ClientRequest request) {
        return save(clients.findById(id).orElseThrow(() -> new NotFoundException("Client introuvable")), request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        clients.deleteById(id);
    }

    private ClientView save(Client client, ClientRequest request) {
        String pattern = request.ticketPattern() == null ? "" : request.ticketPattern().strip();
        new TicketExtractor(pattern); // refuse un format invalide dès la saisie
        Set<String> paths = new LinkedHashSet<>();
        request.repositories().forEach(path -> {
            git.resolve(path.strip()); // refuse un dossier absent ou hors de la racine
            paths.add(path.strip());
        });
        client.update(request.name().strip(), request.authorEmails().strip(), pattern, paths);
        return ClientView.of(clients.save(client));
    }
}
