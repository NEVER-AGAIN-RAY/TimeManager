package com.timeagent.repository;

import com.timeagent.domain.entity.WechatDisambiguationCandidateEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WechatDisambiguationCandidateRepository
        extends JpaRepository<WechatDisambiguationCandidateEntity, Long> {

    List<WechatDisambiguationCandidateEntity> findByUserIdOrderByCandidateOrderAsc(Long userId);

    Optional<WechatDisambiguationCandidateEntity> findByUserIdAndCandidateOrder(Long userId, Integer candidateOrder);

    void deleteByUserId(Long userId);
}
