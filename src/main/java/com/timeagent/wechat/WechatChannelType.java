package com.timeagent.wechat;

public enum WechatChannelType {
    WECHATY,
    WECOM_API;

    public static WechatChannelType fromConfig(String value) {
        if (value == null || value.isBlank()) {
            return WECHATY;
        }
        return switch (value.trim().toLowerCase()) {
            case "wechaty" -> WECHATY;
            case "wecom-api", "wecom_api", "wecomapi" -> WECOM_API;
            default -> throw new IllegalArgumentException("Unsupported wechat channel: " + value);
        };
    }
}
