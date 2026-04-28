package com.timeagent.service.learning;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.timeagent.common.time.TimeProvider;
import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.domain.entity.UserProfileEntity;
import com.timeagent.domain.enums.TaskStatus;
import com.timeagent.repository.MemoryFeedbackRepository;
import com.timeagent.repository.MemoryFeedbackVectorRepository;
import com.timeagent.repository.TaskRepository;
import com.timeagent.repository.UserProfileRepository;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LearningFeedbackServiceTest {

    @Mock
    private MemoryFeedbackRepository memoryFeedbackRepository;

    @Mock
    private MemoryFeedbackVectorRepository memoryFeedbackVectorRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserProfileRepository userProfileRepository;

    @Mock
    private EmbeddingService embeddingService;

    @Mock
    private EfficiencyModel efficiencyModel;

    @Mock
    private TimeProvider timeProvider;

    @InjectMocks
    private LearningFeedbackService learningFeedbackService;

    @Test
    void shouldSaveFeedbackAndWritebackWhenEnoughSamples() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T10:00:00+08:00");
        when(timeProvider.now()).thenReturn(now);
        when(embeddingService.embed(anyString())).thenReturn(List.of(0.1, 0.2, 0.3));
        when(efficiencyModel.durationRatio(30, 36)).thenReturn(1.2);
        when(efficiencyModel.efficiencyScore(30, 36)).thenReturn(83.33);
        when(efficiencyModel.adjustedDuration(30, 40, 0.8, 1.2)).thenReturn(36);

        MemoryFeedbackVectorRepository.SimilarDurationProjection p1 = projection(40, 0.1);
        MemoryFeedbackVectorRepository.SimilarDurationProjection p2 = projection(42, 0.2);
        MemoryFeedbackVectorRepository.SimilarDurationProjection p3 = projection(38, 0.3);
        when(memoryFeedbackVectorRepository.findTopKByUserAndEmbedding(any(), anyString(), anyInt()))
                .thenReturn(List.of(p1, p2, p3));

        UserProfileEntity user = new UserProfileEntity();
        user.setId(1L);
        user.setLearningSampleCount(3);
        user.setEfficiencyFactor(1.0);

        TaskEntity completed = new TaskEntity();
        completed.setId(10L);
        completed.setUser(user);
        completed.setTitle("写周报");
        completed.setStatus(TaskStatus.COMPLETED);
        completed.setPlannedDurationMinutes(30);
        completed.setActualDurationMinutes(36);

        TaskEntity future = new TaskEntity();
        future.setTitle("写周报");
        future.setStatus(TaskStatus.PLANNED);
        future.setPlannedDurationMinutes(30);
        future.setPlannedStartTime(now.plusHours(2));
        when(taskRepository.findByUserIdAndStatusInAndPlannedStartTimeAfterOrderByPlannedStartTimeAsc(
                1L, List.of(TaskStatus.PLANNED, TaskStatus.DEFERRED), now))
                .thenReturn(List.of(future));

        learningFeedbackService.onTaskCompleted(user, completed);

        verify(memoryFeedbackRepository).save(any());
        verify(userProfileRepository).save(user);
        verify(taskRepository).saveAll(any());
    }

    @Test
    void shouldFilterOutFutureTasksOutsideSemanticCluster() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T10:00:00+08:00");
        when(timeProvider.now()).thenReturn(now);
        when(embeddingService.embed(anyString())).thenReturn(List.of(0.1, 0.2));
        when(efficiencyModel.durationRatio(30, 36)).thenReturn(1.2);
        when(efficiencyModel.efficiencyScore(30, 36)).thenReturn(83.33);
        when(efficiencyModel.adjustedDuration(30, 40, 0.8, 1.2)).thenReturn(36);
        when(memoryFeedbackVectorRepository.findTopKByUserAndEmbedding(any(), anyString(), anyInt()))
                .thenReturn(List.of(projection(40, 0.1), projection(40, 0.2), projection(40, 0.3)));

        UserProfileEntity user = new UserProfileEntity();
        user.setId(1L);
        user.setLearningSampleCount(3);
        user.setEfficiencyFactor(1.0);
        TaskEntity completed = new TaskEntity();
        completed.setId(12L);
        completed.setUser(user);
        completed.setTitle("写周报");
        completed.setPlannedDurationMinutes(30);
        completed.setActualDurationMinutes(36);

        TaskEntity similar = new TaskEntity();
        similar.setTitle("写周报");
        similar.setStatus(TaskStatus.PLANNED);
        similar.setPlannedDurationMinutes(30);
        similar.setPlannedStartTime(now.plusHours(1));
        TaskEntity dissimilar = new TaskEntity();
        dissimilar.setTitle("买咖啡豆");
        dissimilar.setStatus(TaskStatus.PLANNED);
        dissimilar.setPlannedDurationMinutes(30);
        dissimilar.setPlannedStartTime(now.plusHours(2));
        when(taskRepository.findByUserIdAndStatusInAndPlannedStartTimeAfterOrderByPlannedStartTimeAsc(
                1L, List.of(TaskStatus.PLANNED, TaskStatus.DEFERRED), now))
                .thenReturn(List.of(similar, dissimilar));

        learningFeedbackService.onTaskCompleted(user, completed);

        verify(taskRepository).saveAll(List.of(similar));
    }

    @Test
    void shouldSkipWhenActualDurationMissing() {
        UserProfileEntity user = new UserProfileEntity();
        user.setId(1L);
        TaskEntity completed = new TaskEntity();
        completed.setId(10L);
        completed.setUser(user);
        completed.setPlannedDurationMinutes(30);
        completed.setActualDurationMinutes(0);

        learningFeedbackService.onTaskCompleted(user, completed);

        verify(memoryFeedbackRepository, never()).save(any());
    }

    @Test
    void shouldIgnoreOutlierAndMismatchedBucketSamples() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-27T10:00:00+08:00");
        when(timeProvider.now()).thenReturn(now);
        when(embeddingService.embed(anyString())).thenReturn(List.of(0.1, 0.2, 0.3));
        when(efficiencyModel.durationRatio(30, 36)).thenReturn(1.2);
        when(efficiencyModel.efficiencyScore(30, 36)).thenReturn(83.33);

        when(memoryFeedbackVectorRepository.findTopKByUserAndEmbedding(any(), anyString(), anyInt()))
                .thenReturn(List.of(
                        projection(40, 30, "auto-learning;bucket=WORK", 0.1),
                        projection(180, 30, "auto-learning;bucket=WORK", 0.1), // outlier ratio=6
                        projection(42, 30, "auto-learning;bucket=LEARNING", 0.1))); // bucket mismatch

        UserProfileEntity user = new UserProfileEntity();
        user.setId(1L);
        user.setLearningSampleCount(2);
        user.setEfficiencyFactor(1.0);
        TaskEntity completed = new TaskEntity();
        completed.setId(10L);
        completed.setUser(user);
        completed.setTitle("写周报");
        completed.setPlannedDurationMinutes(30);
        completed.setActualDurationMinutes(36);

        learningFeedbackService.onTaskCompleted(user, completed);

        verify(taskRepository, never()).saveAll(any());
    }

    private MemoryFeedbackVectorRepository.SimilarDurationProjection projection(int actual, double distance) {
        return projection(actual, 30, "auto-learning;bucket=WORK", distance);
    }

    private MemoryFeedbackVectorRepository.SimilarDurationProjection projection(
            int actual,
            int planned,
            String note,
            double distance) {
        return new MemoryFeedbackVectorRepository.SimilarDurationProjection() {
            @Override
            public Long getId() {
                return 1L;
            }

            @Override
            public Integer getActualDurationMinutes() {
                return actual;
            }

            @Override
            public Integer getPlannedDurationMinutes() {
                return planned;
            }

            @Override
            public String getNote() {
                return note;
            }

            @Override
            public OffsetDateTime getCreatedAt() {
                return OffsetDateTime.parse("2026-04-25T10:00:00+08:00");
            }

            @Override
            public Double getDistance() {
                return distance;
            }
        };
    }
}
