package com.timeagent.service.learning;

import com.timeagent.common.exception.ErrorCode;
import com.timeagent.common.time.TimeProvider;
import com.timeagent.domain.entity.MemoryFeedbackEntity;
import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.domain.entity.UserProfileEntity;
import com.timeagent.domain.enums.TaskStatus;
import com.timeagent.repository.MemoryFeedbackRepository;
import com.timeagent.repository.MemoryFeedbackVectorRepository;
import com.timeagent.repository.TaskRepository;
import com.timeagent.repository.UserProfileRepository;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class LearningFeedbackService {

    private static final int TOP_K = 5;
    private static final int STRONG_ADJUST_THRESHOLD = 3;
    private static final double LOWER_BOUND = 0.8;
    private static final double UPPER_BOUND = 1.2;
    private static final double OUTLIER_RATIO_LOWER = 0.5;
    private static final double OUTLIER_RATIO_UPPER = 2.0;
    private static final double DECAY_PER_DAY = 0.03;

    private final MemoryFeedbackRepository memoryFeedbackRepository;
    private final MemoryFeedbackVectorRepository memoryFeedbackVectorRepository;
    private final TaskRepository taskRepository;
    private final UserProfileRepository userProfileRepository;
    private final EmbeddingService embeddingService;
    private final EfficiencyModel efficiencyModel;
    private final TimeProvider timeProvider;

    @Value("${time-agent.learning.max-distance-threshold:0.35}")
    private double maxDistanceThreshold = 0.35;

    @Value("${time-agent.learning.title-similarity-threshold:0.5}")
    private double titleSimilarityThreshold = 0.5;

    public void onTaskCompleted(UserProfileEntity user, TaskEntity task) {
        int planned = safeDuration(task.getPlannedDurationMinutes());
        int actual = safeDuration(task.getActualDurationMinutes());
        if (actual <= 0) {
            return;
        }
        OffsetDateTime now = timeProvider.now();
        double durationRatio = efficiencyModel.durationRatio(planned, actual);
        double score = efficiencyModel.efficiencyScore(planned, actual);
        try {
            TaskLearningBucket bucket = detectBucket(task.getTitle());
            String semanticText = buildSemanticText(task);
            List<Double> vector = embeddingService.embed(semanticText);
            String vectorLiteral = toVectorLiteral(vector);
            MemoryFeedbackEntity feedback = buildFeedback(user, task, planned, actual, score, vectorLiteral, now, bucket);

            List<MemoryFeedbackVectorRepository.SimilarDurationProjection> similarSamples = querySimilarSamples(
                    user.getId(), task.getId(), vectorLiteral);
            List<MemoryFeedbackVectorRepository.SimilarDurationProjection> qualifiedSamples = similarSamples.stream()
                    .filter(sample -> sampleBucketMatches(sample, bucket))
                    .filter(sample -> sample.getDistance() != null && sample.getDistance() <= maxDistanceThreshold)
                    .filter(this::isQualitySample)
                    .toList();
            int sampleCount = qualifiedSamples.size();
            Integer suggested = sampleCount == 0
                    ? null
                    : (int) Math.round(weightedAverageDuration(qualifiedSamples, planned, now));
            String explanation = buildSuggestionExplanation(bucket, sampleCount, suggested, qualifiedSamples);
            feedback.setNote(explanation);
            memoryFeedbackRepository.save(feedback);

            applyWriteback(user, task, now, durationRatio, sampleCount, suggested);

            log.info(
                    "learning_feedback_applied userId={} taskId={} planned={} actual={} score={} similarityTopK={} suggested={} ratio={}",
                    user.getId(),
                    task.getId(),
                    planned,
                    actual,
                    score,
                    sampleCount,
                    suggested,
                    durationRatio);
            if (suggested != null) {
                log.info("learning_suggestion_explain userId={} taskId={} detail={}", user.getId(), task.getId(), explanation);
            }
        } catch (Exception ex) {
            log.warn(
                    "learning_feedback_degraded userId={} taskId={} code={} message={}",
                    user.getId(),
                    task.getId(),
                    ErrorCode.LEARNING_EMBEDDING_FAILED.getCode(),
                    ex.getMessage());
        }
    }

    private List<MemoryFeedbackVectorRepository.SimilarDurationProjection> querySimilarSamples(
            Long userId,
            Long taskId,
            String vectorLiteral) {
        try {
            return memoryFeedbackVectorRepository.findTopKByUserAndEmbedding(userId, vectorLiteral, TOP_K);
        } catch (Exception ex) {
            log.warn(
                    "learning_feedback_vector_query_failed userId={} taskId={} code={} message={}",
                    userId,
                    taskId,
                    ErrorCode.LEARNING_VECTOR_QUERY_FAILED.getCode(),
                    ex.getMessage());
            return List.of();
        }
    }

    private void applyWriteback(
            UserProfileEntity user,
            TaskEntity completedTask,
            OffsetDateTime now,
            double durationRatio,
            int similarityCount,
            Integer suggestedDuration) {
        int samples = user.getLearningSampleCount() == null ? 0 : user.getLearningSampleCount();
        double oldFactor = user.getEfficiencyFactor() == null ? 1.0 : user.getEfficiencyFactor();
        double newFactor = samples == 0 ? durationRatio : oldFactor * 0.8 + durationRatio * 0.2;
        user.setEfficiencyFactor(newFactor);
        user.setLearningSampleCount(samples + 1);
        user.setLastLearningAt(now);
        userProfileRepository.save(user);

        if (suggestedDuration == null || similarityCount < STRONG_ADJUST_THRESHOLD) {
            return;
        }
        List<TaskEntity> futureTasks = taskRepository.findByUserIdAndStatusInAndPlannedStartTimeAfterOrderByPlannedStartTimeAsc(
                user.getId(),
                List.of(TaskStatus.PLANNED, TaskStatus.DEFERRED),
                now);
        futureTasks = futureTasks.stream()
                .filter(task -> titleSimilarity(task.getTitle(), completedTask.getTitle()) >= titleSimilarityThreshold)
                .toList();
        for (TaskEntity task : futureTasks) {
            int current = safeDuration(task.getPlannedDurationMinutes());
            int adjusted = efficiencyModel.adjustedDuration(current, suggestedDuration, LOWER_BOUND, UPPER_BOUND);
            task.setPlannedDurationMinutes(adjusted);
            if (task.getPlannedStartTime() != null) {
                task.setPlannedEndTime(task.getPlannedStartTime().plusMinutes(adjusted));
            }
        }
        if (!futureTasks.isEmpty()) {
            taskRepository.saveAll(futureTasks);
        }
    }

    private String buildSemanticText(TaskEntity task) {
        return "title=" + task.getTitle()
                + ",priority=" + task.getPriority()
                + ",planned=" + safeDuration(task.getPlannedDurationMinutes())
                + ",status=" + task.getStatus();
    }

    private MemoryFeedbackEntity buildFeedback(
            UserProfileEntity user,
            TaskEntity task,
            int planned,
            int actual,
            double score,
            String vectorLiteral,
            OffsetDateTime now,
            TaskLearningBucket bucket) {
        MemoryFeedbackEntity feedback = new MemoryFeedbackEntity();
        feedback.setUser(user);
        feedback.setTask(task);
        feedback.setPlannedDurationMinutes(planned);
        feedback.setActualDurationMinutes(actual);
        feedback.setEfficiencyScore(score);
        feedback.setNote("auto-learning;bucket=" + bucket.name());
        feedback.setEmbedding(vectorLiteral);
        return feedback;
    }

    private String toVectorLiteral(List<Double> vector) {
        StringBuilder builder = new StringBuilder("[");
        for (int i = 0; i < vector.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(vector.get(i));
        }
        builder.append(']');
        return builder.toString();
    }

    private int safeDuration(Integer minutes) {
        return minutes == null ? 0 : Math.max(0, minutes);
    }

    private double weightedAverageDuration(
            List<MemoryFeedbackVectorRepository.SimilarDurationProjection> samples,
            int fallback,
            OffsetDateTime now) {
        double weightedSum = 0.0;
        double weightTotal = 0.0;
        for (MemoryFeedbackVectorRepository.SimilarDurationProjection sample : samples) {
            double distance = sample.getDistance() == null ? 1.0 : sample.getDistance();
            double distanceWeight = 1.0 / Math.max(0.05, distance);
            double recencyWeight = sample.getCreatedAt() == null
                    ? 1.0
                    : Math.exp(-DECAY_PER_DAY * Math.max(0, ChronoUnit.DAYS.between(sample.getCreatedAt(), now)));
            double weight = distanceWeight * recencyWeight;
            weightedSum += sample.getActualDurationMinutes() * weight;
            weightTotal += weight;
        }
        return weightTotal <= 0 ? fallback : weightedSum / weightTotal;
    }

    private boolean isQualitySample(MemoryFeedbackVectorRepository.SimilarDurationProjection sample) {
        if (sample.getActualDurationMinutes() == null || sample.getActualDurationMinutes() <= 0) {
            return false;
        }
        if (sample.getPlannedDurationMinutes() == null || sample.getPlannedDurationMinutes() <= 0) {
            return true;
        }
        double ratio = (double) sample.getActualDurationMinutes() / sample.getPlannedDurationMinutes();
        return ratio >= OUTLIER_RATIO_LOWER && ratio <= OUTLIER_RATIO_UPPER;
    }

    private boolean sampleBucketMatches(
            MemoryFeedbackVectorRepository.SimilarDurationProjection sample,
            TaskLearningBucket expectedBucket) {
        if (sample.getNote() == null || !sample.getNote().contains("bucket=")) {
            return true;
        }
        String[] parts = sample.getNote().split("bucket=");
        if (parts.length < 2) {
            return true;
        }
        String marker = parts[1].split("[;\\s]")[0].trim();
        return expectedBucket.name().equals(marker);
    }

    private String buildSuggestionExplanation(
            TaskLearningBucket bucket,
            int sampleCount,
            Integer suggested,
            List<MemoryFeedbackVectorRepository.SimilarDurationProjection> samples) {
        if (suggested == null) {
            return "auto-learning;bucket=" + bucket.name() + ";reason=样本不足，暂不调整";
        }
        String distances = samples.stream()
                .map(sample -> sample.getDistance() == null ? "n/a" : String.format(Locale.ROOT, "%.3f", sample.getDistance()))
                .collect(Collectors.joining(","));
        return "auto-learning;bucket="
                + bucket.name()
                + ";reason=参考同类任务样本"
                + sampleCount
                + "条并按相似度+时间衰减加权;suggested="
                + suggested
                + ";distances="
                + distances;
    }

    private TaskLearningBucket detectBucket(String title) {
        String text = title == null ? "" : title.toLowerCase(Locale.ROOT);
        if (containsAny(text, "学习", "复习", "背", "课程", "读书", "刷题")) {
            return TaskLearningBucket.LEARNING;
        }
        if (containsAny(text, "报告", "周报", "会议", "方案", "代码", "开发", "需求", "邮件")) {
            return TaskLearningBucket.WORK;
        }
        if (containsAny(text, "打扫", "做饭", "买菜", "洗衣", "家务")) {
            return TaskLearningBucket.HOUSEHOLD;
        }
        return TaskLearningBucket.GENERAL;
    }

    private boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private enum TaskLearningBucket {
        LEARNING,
        WORK,
        HOUSEHOLD,
        GENERAL
    }

    private double titleSimilarity(String a, String b) {
        Set<String> tokensA = tokenize(a);
        Set<String> tokensB = tokenize(b);
        if (tokensA.isEmpty() || tokensB.isEmpty()) {
            return 0.0;
        }
        long intersection = tokensA.stream().filter(tokensB::contains).count();
        long union = tokensA.size() + tokensB.size() - intersection;
        return union == 0 ? 0.0 : (double) intersection / union;
    }

    private Set<String> tokenize(String text) {
        if (text == null) {
            return Set.of();
        }
        String normalized = text.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{IsHan}\\p{Alnum}\\s]", " ");
        return Arrays.stream(normalized.split("\\s+"))
                .map(String::trim)
                .filter(token -> !token.isBlank())
                .collect(Collectors.toSet());
    }
}
