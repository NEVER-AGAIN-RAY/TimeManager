package com.timeagent.wechat;

import static org.assertj.core.api.Assertions.assertThat;

import com.timeagent.domain.entity.TaskEntity;
import com.timeagent.service.replan.model.ConflictDetail;
import com.timeagent.service.replan.model.ConflictType;
import com.timeagent.service.replan.model.ReplanFallbackAction;
import com.timeagent.service.replan.model.ReplanResult;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReplanMessageTemplateTest {

    private final ReplanMessageTemplate template = new ReplanMessageTemplate();

    @Test
    void shouldRenderReadableTemplateForConflict() {
        ReplanResult result = new ReplanResult(
                true,
                ReplanFallbackAction.MOVE_MOVABLE_ONLY,
                List.of(new TaskEntity(), new TaskEntity()),
                List.of(new ConflictDetail(ConflictType.DEADLINE_EXCEEDED, 1L, "任务A", "超过2小时")),
                "已回退处理");

        String reply = template.renderInterruptReply("写周报", result);

        assertThat(reply).contains("紧急插单已安排");
        assertThat(reply).contains("回退策略=仅移动可移动任务");
        assertThat(reply).contains("任务超过截止时间");
    }
}
