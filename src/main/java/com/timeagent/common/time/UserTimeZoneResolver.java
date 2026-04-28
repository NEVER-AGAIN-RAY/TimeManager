package com.timeagent.common.time;

import com.timeagent.domain.entity.UserProfileEntity;
import com.timeagent.repository.UserProfileRepository;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserTimeZoneResolver {

    private final UserProfileRepository userProfileRepository;

    @Value("${time-agent.timezone:Asia/Shanghai}")
    private String defaultTimeZone;

    public ZoneId resolveForUser(Long userId) {
        return userProfileRepository.findById(userId)
                .map(UserProfileEntity::getTimeZone)
                .filter(zone -> !zone.isBlank())
                .map(ZoneId::of)
                .orElseGet(() -> ZoneId.of(defaultTimeZone));
    }
}
