package com.timeagent.repository;

import com.timeagent.domain.entity.WechatConversationStateEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WechatConversationStateRepository extends JpaRepository<WechatConversationStateEntity, Long> {

    Optional<WechatConversationStateEntity> findByUserId(Long userId);
}
