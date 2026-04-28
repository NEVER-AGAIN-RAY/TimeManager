package com.timeagent.repository;

import com.timeagent.domain.entity.WechatSessionContextEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WechatSessionContextRepository extends JpaRepository<WechatSessionContextEntity, Long> {

    Optional<WechatSessionContextEntity> findByUserId(Long userId);
}
