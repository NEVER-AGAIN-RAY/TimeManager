package com.timeagent.repository;

import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface MemoryFeedbackVectorRepository extends Repository<Object, Long> {

    @Query(
            value = """
            select
                mf.id as id,
                mf.actual_duration_minutes as actualDurationMinutes,
                mf.planned_duration_minutes as plannedDurationMinutes,
                mf.note as note,
                mf.created_at as createdAt,
                (mf.embedding <=> cast(:embedding as vector)) as distance
            from memory_feedback mf
            where mf.user_id = :userId
              and mf.embedding is not null
            order by mf.embedding <=> cast(:embedding as vector) asc
            limit :topK
            """,
            nativeQuery = true)
    List<SimilarDurationProjection> findTopKByUserAndEmbedding(
            @Param("userId") Long userId,
            @Param("embedding") String embedding,
            @Param("topK") int topK);

    interface SimilarDurationProjection {
        Long getId();

        Integer getActualDurationMinutes();

        Integer getPlannedDurationMinutes();

        String getNote();

        java.time.OffsetDateTime getCreatedAt();

        Double getDistance();
    }
}
