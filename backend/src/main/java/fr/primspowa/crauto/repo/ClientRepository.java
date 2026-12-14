package fr.primspowa.crauto.repo;

import fr.primspowa.crauto.model.Client;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClientRepository extends JpaRepository<Client, Long> {
}
