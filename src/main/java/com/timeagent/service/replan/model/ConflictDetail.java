package com.timeagent.service.replan.model;

public record ConflictDetail(
        ConflictType type,
        Long taskId,
        String reference,
        String reason) {

    public String toReadableText() {
        return switch (type) {
            case OVERLAP_FIXED_EVENT -> "与固定日程冲突";
            case NO_AVAILABLE_SLOT_TODAY -> "当天剩余时段不足";
            case IMMOVABLE_TASK_BLOCKING -> "不可移动任务阻塞";
            case DEADLINE_EXCEEDED -> "任务超过截止时间";
            case FIXED_EVENT_SHIFT_APPLIED -> "为避让固定日程已自动顺延";
            case BUFFER_CAPACITY_EXCEEDED -> "缓冲区容量已达上限";
        } + "（" + reason + "）";
    }
}
