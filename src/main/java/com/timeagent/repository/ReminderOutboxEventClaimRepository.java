package com.timeagent.repository;

import com.timeagent.domain.entity.ReminderOutboxEventEntity;
import java.time.OffsetDateTime;
import java.util.List;

public interface ReminderOutboxEventClaimRepository {

    List<ReminderOutboxEventEntity> claimDispatchableEvents(OffsetDateTime now, int batchSize);
}
