# 硅基流动 DeepSeek API 配置

## API 地址
- Base URL: `https://api.siliconflow.cn/v1`
- API Key: `sk-qxeqjasfgocsfvrwuqfnvtwzxbwsjioqivdisiwwtjiarluw`

## 支持的模型
根据硅基流动官网，支持的 DeepSeek 模型：
- `deepseek-chat`
- `deepseek-v4-flash` (DeepSeek V4 Flash)
- `deepseek-v4` (DeepSeek V4)
- `deepseek-reasoner`

## 配置示例
```bash
export TIME_AGENT_AI_BASE_URL=https://api.siliconflow.cn/v1
export TIME_AGENT_AI_API_KEY=sk-qxeqjasfgocsfvrwuqfnvtwzxbwsjioqivdisiwwtjiarluw
export TIME_AGENT_CHAT_MODEL=deepseek-v4-flash
```

## 我们的配置
在你的项目 .env 文件中，我们将设置：
```
DEEPSEEK_API_KEY=sk-qxeqjasfgocsfvrwuqfnvtwzxbwsjioqivdisiwwtjiarluw
TIME_AGENT_AI_BASE_URL=https://api.siliconflow.cn/v1
TIME_AGENT_CHAT_MODEL=deepseek-v4-flash
SPRING_AI_OPENAI_BASE_URL=https://api.siliconflow.cn/v1
SPRING_AI_OPENAI_API_KEY=sk-qxeqjasfgocsfvrwuqfnvtwzxbwsjioqivdisiwwtjiarluw
```