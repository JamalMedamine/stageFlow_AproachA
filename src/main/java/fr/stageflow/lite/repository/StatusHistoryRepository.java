package fr.stageflow.lite.repository;

import fr.stageflow.lite.domain.StatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.List;

public interface StatusHistoryRepository extends JpaRepository<StatusHistory, Long> {
    @EntityGraph(attributePaths = "actor")
    List<StatusHistory> findByEntityTypeAndEntityIdOrderByChangedAtAsc(String entityType, Long entityId);
}
