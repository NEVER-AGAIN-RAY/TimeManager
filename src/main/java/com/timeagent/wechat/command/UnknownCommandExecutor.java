package com.timeagent.wechat.command;

import com.timeagent.common.exception.BizException;
import com.timeagent.common.exception.ErrorCode;
import org.springframework.stereotype.Component;

@Component
public class UnknownCommandExecutor implements CommandExecutor {

    @Override
    public CommandType supportType() {
        return CommandType.UNKNOWN;
    }

    @Override
    public String execute(CommandExecutionContext context) {
        throw new BizException(
                ErrorCode.INVALID_COMMAND,
                "无法识别命令。可用示例：插单 写周报 / 开始 写周报 / 完成 写周报 35 / 推迟 写周报 15 / 取消 写周报 / 今日计划 / 查看缓冲区");
    }
}
