package com.timeagent.controller;

import com.timeagent.common.web.ApiResponse;
import com.timeagent.wechat.WeChatGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Profile({"local", "dev"})
@RestController
@RequestMapping("/api/v1/schedules/wechat")
@RequiredArgsConstructor
public class WechatDebugController {

    private final WeChatGateway weChatGateway;

    @PostMapping("/debug")
    public ApiResponse<String> handleWechatDebugCommand(
            @RequestParam String wechatId,
            @RequestParam String content,
            @RequestParam(required = false) String externalMessageId) {
        return ApiResponse.ok(weChatGateway.handleIncomingMessage(wechatId, content, externalMessageId));
    }
}
