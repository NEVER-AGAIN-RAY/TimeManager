package com.timeagent.domain.entity;

import com.timeagent.domain.enums.ReminderStage;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "reminder_failure_log")
public class ReminderFailureLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "task_id", nullable = false)
    private Long taskId;

    @Enumerated(EnumType.STRING)
    @Column(name = "stage", nullable = false, length = 16)
    private ReminderStage stage;

    @Column(name = "attempt", nullable = false)
    private Integer attempt;

    @Column(name = "error_message", nullable = false, length = 500)
    private String errorMessage;

    @Column(name = "failed_at", nullable = false)
    private OffsetDateTime failedAt;
}
