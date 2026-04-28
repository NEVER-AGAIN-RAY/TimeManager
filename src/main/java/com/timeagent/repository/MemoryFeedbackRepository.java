package com.timeagent.repository;

import com.timeagent.domain.entity.MemoryFeedbackEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MemoryFeedbackRepository extends JpaRepository<MemoryFeedbackEntity, Long> {

    List<MemoryFeedbackEntity> findTop100ByUserIdOrderByCreatedAtDesc(Long userId);

    long countByUserId(Long userId);

    Optional<MemoryFeedbackEntity> findTopByTaskIdOrderByCreatedAtDesc(Long taskId);
}
