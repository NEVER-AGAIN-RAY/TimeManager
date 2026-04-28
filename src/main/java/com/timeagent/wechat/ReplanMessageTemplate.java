package com.timeagent.wechat;

import com.timeagent.service.replan.model.ConflictDetail;
import com.timeagent.service.replan.model.ReplanFallbackAction;
import com.timeagent.service.replan.model.ReplanResult;
import org.springframework.stereotype.Component;

@Component
public class ReplanMessageTemplate {

    public String renderInterruptReply(String taskTitle, ReplanResult result) {
        String head = switch (result.fallbackAction()) {
            case BUFFERED_ONLY -> "已加入缓冲区：" + taskTitle + "，当前主线任务保持不变。";
            case MOVE_MOVABLE_ONLY -> "紧急插单已安排：" + taskTitle + "，已仅重排可移动任务。";
            case NONE -> "紧急插单已安排：" + taskTitle + "，已重排今日后续任务。";
            case FAILED -> "插单失败：" + taskTitle + "，请稍后重试。";
        };

        StringBuilder explain = new StringBuilder("影响任务数=").append(result.impactedTaskCount())
                .append("，回退策略=").append(toReadableFallback(result.fallbackAction()));

        if (!result.conflicts().isEmpty()) {
            ConflictDetail first = result.conflicts().get(0);
            explain.append("，首个冲突=").append(first.toReadableText());
        }
        if (result.summary() != null && !result.summary().isBlank()) {
            explain.append("，说明=").append(result.summary());
        }
        return head + "\n" + explain;
    }

    private String toReadableFallback(ReplanFallbackAction action) {
        return switch (action) {
            case NONE -> "无";
            case BUFFERED_ONLY -> "仅缓冲";
            case MOVE_MOVABLE_ONLY -> "仅移动可移动任务";
            case FAILED -> "失败";
        };
    }
}
