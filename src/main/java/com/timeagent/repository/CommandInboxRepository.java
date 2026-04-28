package com.timeagent.repository;

import com.timeagent.domain.entity.CommandInboxEntity;
import java.time.OffsetDateTime;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommandInboxRepository extends JpaRepository<CommandInboxEntity, Long> {

    boolean existsByWechatIdAndExternalMessageId(String wechatId, String externalMessageId);

    boolean existsByWechatIdAndMessageFingerprintAndBucketStart(
            String wechatId,
            String messageFingerprint,
            OffsetDateTime bucketStart);
}
