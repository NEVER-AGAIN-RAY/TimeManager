package com.timeagent.domain.entity;

import com.timeagent.wechat.DialogueState;
import com.timeagent.wechat.command.CommandType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.EntityListeners;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Getter
@Setter
@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "wechat_conversation_state")
public class WechatConversationStateEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "state", nullable = false, length = 32)
    private DialogueState state;

    @Enumerated(EnumType.STRING)
    @Column(name = "pending_intent", length = 32)
    private CommandType pendingIntent;

    @Column(name = "pending_task_hint", length = 200)
    private String pendingTaskHint;

    @Column(name = "pending_actual_duration_minutes")
    private Integer pendingActualDurationMinutes;

    @Column(name = "pending_defer_minutes")
    private Integer pendingDeferMinutes;

    @Column(name = "expires_at", nullable = false)
    private OffsetDateTime expiresAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
