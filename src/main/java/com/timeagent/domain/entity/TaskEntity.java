package com.timeagent.domain.entity;

import com.timeagent.domain.enums.TaskPriority;
import com.timeagent.domain.enums.ReminderStage;
import com.timeagent.domain.enums.TaskStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import jakarta.persistence.EntityListeners;

@Getter
@Setter
@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "task_plan")
public class TaskEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserProfileEntity user;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "planned_start_time", nullable = false)
    private OffsetDateTime plannedStartTime;

    @Column(name = "planned_end_time", nullable = false)
    private OffsetDateTime plannedEndTime;

    @Column(name = "planned_duration_minutes", nullable = false)
    private Integer plannedDurationMinutes;

    @Column(name = "actual_duration_minutes")
    private Integer actualDurationMinutes;

    @Column(name = "deadline")
    private OffsetDateTime deadline;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 16)
    private TaskPriority priority;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private TaskStatus status;

    @Column(name = "buffered", nullable = false)
    private Boolean buffered = false;

    @Column(name = "movable", nullable = false)
    private Boolean movable = true;

    @Column(name = "next_reminder_at")
    private OffsetDateTime nextReminderAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "last_reminder_stage", length = 16)
    private ReminderStage lastReminderStage;

    @Column(name = "reminder_dedup_key", length = 128)
    private String reminderDedupKey;

    @Column(name = "reminder_attempt_count", nullable = false)
    private Integer reminderAttemptCount = 0;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
