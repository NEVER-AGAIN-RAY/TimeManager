package com.timeagent.domain.entity;

import static org.assertj.core.api.Assertions.assertThat;

import com.timeagent.TimeAgentApplication;
import jakarta.persistence.EntityListeners;
import java.lang.reflect.Field;
import org.junit.jupiter.api.Test;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

class AuditingAnnotationsTest {

    @Test
    void shouldEnableJpaAuditingOnApplication() {
        assertThat(TimeAgentApplication.class.getAnnotations())
                .anyMatch(annotation -> annotation.annotationType().getSimpleName().equals("EnableJpaAuditing"));
    }

    @Test
    void shouldMarkTaskEntityWithCreatedAndUpdatedAuditAnnotations() throws Exception {
        assertAuditingListener(TaskEntity.class);
        assertFieldAnnotated(TaskEntity.class, "createdAt", CreatedDate.class);
        assertFieldAnnotated(TaskEntity.class, "updatedAt", LastModifiedDate.class);
    }

    @Test
    void shouldMarkUserProfileEntityWithCreatedAndUpdatedAuditAnnotations() throws Exception {
        assertAuditingListener(UserProfileEntity.class);
        assertFieldAnnotated(UserProfileEntity.class, "createdAt", CreatedDate.class);
        assertFieldAnnotated(UserProfileEntity.class, "updatedAt", LastModifiedDate.class);
    }

    @Test
    void shouldMarkReminderOutboxEntityWithCreatedAndUpdatedAuditAnnotations() throws Exception {
        assertAuditingListener(ReminderOutboxEventEntity.class);
        assertFieldAnnotated(ReminderOutboxEventEntity.class, "createdAt", CreatedDate.class);
        assertFieldAnnotated(ReminderOutboxEventEntity.class, "updatedAt", LastModifiedDate.class);
    }

    private void assertAuditingListener(Class<?> entityClass) {
        EntityListeners listeners = entityClass.getAnnotation(EntityListeners.class);
        assertThat(listeners).isNotNull();
        assertThat(listeners.value()).contains(AuditingEntityListener.class);
    }

    private void assertFieldAnnotated(Class<?> entityClass, String fieldName, Class<?> annotationClass) throws Exception {
        Field field = entityClass.getDeclaredField(fieldName);
        assertThat(field.getAnnotations())
                .anyMatch(annotation -> annotation.annotationType().equals(annotationClass));
    }
}
