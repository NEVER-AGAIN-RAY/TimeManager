package com.timeagent.service.replan.model;

public enum ConflictType {
    OVERLAP_FIXED_EVENT,
    NO_AVAILABLE_SLOT_TODAY,
    IMMOVABLE_TASK_BLOCKING,
    DEADLINE_EXCEEDED,
    FIXED_EVENT_SHIFT_APPLIED,
    BUFFER_CAPACITY_EXCEEDED
}
