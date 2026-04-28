package com.timeagent.wechat;

import com.timeagent.domain.entity.TaskEntity;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class WechatSchedulePresenter {

    public String presentDailySchedule(List<TaskEntity> tasks) {
        if (tasks.isEmpty()) {
            return "今日暂无任务安排。";
        }
        StringBuilder sb = new StringBuilder("今日计划：\n");
        for (TaskEntity task : tasks) {
            sb.append("- ")
                    .append(task.getPlannedStartTime().toLocalTime())
                    .append("~")
                    .append(task.getPlannedEndTime().toLocalTime())
                    .append(" ")
                    .append(task.getTitle())
                    .append(" [")
                    .append(task.getStatus())
                    .append("]\n");
        }
        return sb.toString().trim();
    }

    public String presentBufferedTasks(List<TaskEntity> tasks) {
        if (tasks.isEmpty()) {
            return "当前缓冲区为空。";
        }
        StringBuilder sb = new StringBuilder("缓冲区任务：\n");
        for (TaskEntity task : tasks) {
            sb.append("- ")
                    .append(task.getPlannedStartTime().toLocalTime())
                    .append(" ")
                    .append(task.getTitle())
                    .append(" [")
                    .append(task.getStatus())
                    .append("]\n");
        }
        return sb.toString().trim();
    }
}
