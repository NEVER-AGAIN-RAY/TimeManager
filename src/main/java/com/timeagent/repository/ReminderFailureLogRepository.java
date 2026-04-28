package com.timeagent.repository;

import com.timeagent.domain.entity.ReminderFailureLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReminderFailureLogRepository extends JpaRepository<ReminderFailureLogEntity, Long> {}
