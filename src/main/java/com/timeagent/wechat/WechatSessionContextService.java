package com.timeagent.wechat;

import com.timeagent.common.time.TimeProvider;
import com.timeagent.domain.entity.WechatSessionContextEntity;
import com.timeagent.repository.WechatSessionContextRepository;
import com.timeagent.wechat.command.CommandType;
import java.time.OffsetDateTime;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WechatSessionContextService {

    private final WechatSessionContextRepository repository;
    private final TimeProvider timeProvider;
    private final WechatCommandProperties properties;

    public String resolveTaskTitle(Long userId, CommandType type, String taskTitle) {
        if (type != CommandType.START_TASK
                && type != CommandType.COMPLETE_TASK
                && type != CommandType.DEFER_TASK
                && type != CommandType.CANCEL_TASK) {
            return taskTitle;
        }
        if (taskTitle != null && !taskTitle.isBlank()) {
            return taskTitle;
        }
        OffsetDateTime now = timeProvider.now();
        Optional<WechatSessionContextEntity> context = repository.findByUserId(userId);
        if (context.isEmpty()) {
            return null;
        }
        WechatSessionContextEntity value = context.get();
        if (value.getUpdatedAt().plusMinutes(properties.getSessionTtlMinutes()).isBefore(now)) {
            return null;
        }
        return value.getLastTaskTitle();
    }

    public void rememberTaskTitle(Long userId, String taskTitle) {
        if (taskTitle == null || taskTitle.isBlank()) {
            return;
        }
        WechatSessionContextEntity context = repository.findByUserId(userId).orElseGet(WechatSessionContextEntity::new);
        context.setUserId(userId);
        context.setLastTaskTitle(taskTitle.trim());
        repository.save(context);
    }
}
