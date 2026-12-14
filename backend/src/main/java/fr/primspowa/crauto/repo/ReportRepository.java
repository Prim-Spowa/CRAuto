package fr.primspowa.crauto.repo;

import fr.primspowa.crauto.model.Report;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReportRepository extends JpaRepository<Report, Long> {
    Optional<Report> findByClientIdAndMonth(Long clientId, String month);

    List<Report> findByMonth(String month);
}
