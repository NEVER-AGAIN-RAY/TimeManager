#!/usr/bin/env bash
set -e

# 服务器信息
SERVER_IP="106.12.160.245"
ROOT_PASSWORD="Involute@310169"
PROJECT_PATH="/opt/time-agent"

# 临时文件路径
TEMP_SCRIPT="/tmp/deploy-time-agent.sh"

# 创建部署脚本
cat > "$TEMP_SCRIPT" << 'EOF'
#!/usr/bin/env bash
set -e

echo "=== Time-Agent 部署脚本 (硅基流动 DeepSeek V4 Flash) ==="
echo "开始时间: $(date)"
echo ""

# 1. 安装必要软件
echo "1. 更新系统并安装必要软件..."
apt update -y
apt install -y \
    apt-transport-https \
    ca-certificates \
    curl \
    software-properties-common \
    git \
    maven \
    vim \
    nano \
    net-tools \
    htop \
    wget

# 2. 安装 Docker
echo "2. 安装 Docker..."
if ! command -v docker &> /dev/null; then
    # 添加 Docker 官方 GPG 密钥
    install -m 0755 -d /etc/apt/keyrings
    curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
    chmod a+r /etc/apt/keyrings/docker.asc
    
    # 添加仓库
    echo \
      "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu \
      $(. /etc/os-release && echo "$VERSION_CODENAME") stable" | \
      tee /etc/apt/sources.list.d/docker.list > /dev/null
    
    # 安装 Docker Engine
    apt update -y
    apt install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
else
    echo "  Docker 已安装"
fi

# 3. 安装 Docker Compose（独立版本）
echo "3. 安装 Docker Compose..."
if ! command -v docker-compose &> /dev/null; then
    DOCKER_COMPOSE_VERSION="v2.29.7"
    curl -SL "https://github.com/docker/compose/releases/download/${DOCKER_COMPOSE_VERSION}/docker-compose-$(uname -s)-$(uname -m)" \
        -o /usr/local/bin/docker-compose
    chmod +x /usr/local/bin/docker-compose
    ln -sf /usr/local/bin/docker-compose /usr/bin/docker-compose
else
    echo "  Docker Compose 已安装"
fi

# 4. 确保 Docker 服务运行并设置用户权限
echo "4. 配置 Docker 服务..."
systemctl start docker
systemctl enable docker
usermod -aG docker root

# 5. 创建项目目录
echo "5. 创建项目目录..."
mkdir -p /opt/time-agent
cd /opt/time-agent

# 6. 克隆或更新代码
echo "6. 获取项目代码..."
if [ ! -f "pom.xml" ]; then
    git clone https://github.com/NEVER-AGAIN-RAY/TimeManager.git .
else
    git pull
fi

# 7. 创建优化的 docker-compose.yml
echo "7. 创建 4GB 优化的 docker-compose 配置..."
cat > docker-compose.yml << 'DOCKER_COMPOSE_EOF'
services:
  app:
    build: .
    container_name: time-agent-app
    restart: unless-stopped
    env_file:
      - .env
    ports:
      - "8080:8080"
    depends_on:
      postgres:
        condition: service_healthy
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:8080/actuator/health"]
      interval: 30s
      timeout: 10s
      retries: 3
      start_period: 40s
    deploy:
      resources:
        limits:
          memory: 2G
          cpus: "1.5"
        reservations:
          memory: 1G
    environment:
      - JAVA_TOOL_OPTIONS=-Xmx1g -Xms512m -XX:+UseG1GC -XX:MaxGCPauseMillis=100

  postgres:
    image: pgvector/pgvector:pg16
    container_name: time-agent-postgres
    restart: unless-stopped
    environment:
      POSTGRES_DB: ${POSTGRES_DB:-time_agent}
      POSTGRES_USER: ${POSTGRES_USER:-time_agent}
      POSTGRES_PASSWORD: ${POSTGRES_PASSWORD:-TimeAgent@123456}
    volumes:
      - pgdata:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U ${POSTGRES_USER:-time_agent}"]
      interval: 10s
      timeout: 5s
      retries: 5
    deploy:
      resources:
        limits:
          memory: 1.5G
          cpus: "0.5"
        reservations:
          memory: 512M
    shm_size: 128m

volumes:
  pgdata:
DOCKER_COMPOSE_EOF

# 8. 创建环境变量文件（硅基流动 DeepSeek V4 Flash）
echo "8. 创建环境变量配置..."
cat > .env << 'ENV_EOF'
# ===== 硅基流动 DeepSeek API 配置 =====
# 硅基流动 API 地址
SPRING_AI_OPENAI_BASE_URL=https://api.siliconflow.cn/v1
SPRING_AI_OPENAI_API_KEY=sk-qxeqjasfgocsfvrwuqfnvtwzxbwsjioqivdisiwwtjiarluw

# 兼容配置
TIME_AGENT_AI_BASE_URL=https://api.siliconflow.cn/v1
TIME_AGENT_AI_API_KEY=sk-qxeqjasfgocsfvrwuqfnvtwzxbwsjioqivdisiwwtjiarluw
DEEPSEEK_API_KEY=sk-qxeqjasfgocsfvrwuqfnvtwzxbwsjioqivdisiwwtjiarluw

# ===== 模型配置 =====
# 使用 DeepSeek V4 Flash 模型
TIME_AGENT_CHAT_MODEL=deepseek-v4-flash
SPRING_AI_OPENAI_CHAT_OPTIONS_MODEL=deepseek-v4-flash

# ===== 数据库配置 =====
SPRING_PROFILES_ACTIVE=prod
POSTGRES_DB=time_agent
POSTGRES_USER=time_agent
POSTGRES_PASSWORD=TimeAgent@123456
SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/time_agent
SPRING_DATASOURCE_USERNAME=time_agent
SPRING_DATASOURCE_PASSWORD=TimeAgent@123456

# ===== 应用配置 =====
TIME_AGENT_TIMEZONE=Asia/Shanghai
TIME_AGENT_AI_PROVIDER_NAME=openai-compatible
REMINDER_PRE_TASK_MINUTES=10
REMINDER_IN_TASK_INTERVAL_MINUTES=15
WECHAT_ACTIVE_CHANNEL=none  # 暂时不启用微信

# ===== Java 优化配置 =====
SPRING_AI_OPENAI_CHAT_OPTIONS_TEMPERATURE=0.2
SPRING_AI_OPENAI_CHAT_OPTIONS_TOP_P=0.9
SPRING_AI_OPENAI_CHAT_OPTIONS_MAX_TOKENS=2000

# ===== 服务发现 =====
TIME_AGENT_IMAGE=local-build
ENV_EOF

# 9. 创建备份的 application-local.yml（如果有问题时的备用方案）
echo "9. 创建备用配置..."
mkdir -p config_backup
cat > config_backup/application-local.yml << 'LOCAL_YML_EOF'
spring:
  ai:
    openai:
      base-url: https://api.siliconflow.cn/v1
      api-key: ${DEEPSEEK_API_KEY}
      chat:
        options:
          model: deepseek-v4-flash
          temperature: 0.2
          max-tokens: 2000
          top-p: 0.9
      
time-agent:
  ai:
    provider-name: openai-compatible
LOCAL_YML_EOF

# 10. 修改主配置文件以支持硅基流动 API
echo "10. 更新应用配置文件..."
if [ -f "src/main/resources/application.yml" ]; then
    # 备份原始配置
    cp src/main/resources/application.yml src/main/resources/application.yml.backup.$(date +%Y%m%d%H%M%S)
    
    # 创建临时文件
    TEMP_FILE=$(mktemp)
    cat src/main/resources/application.yml | sed \
        -e 's|base-url:.*|base-url: ${TIME_AGENT_AI_BASE_URL:https://api.siliconflow.cn/v1}|' \
        -e 's|api-key:.*|api-key: ${TIME_AGENT_AI_API_KEY:${DEEPSEEK_API_KEY:}}|' \
        -e 's|model:.*|model: ${TIME_AGENT_CHAT_MODEL:deepseek-v4-flash}|' \
        > "$TEMP_FILE"
    
    mv "$TEMP_FILE" src/main/resources/application.yml
    echo "  配置文件已更新"
fi

# 11. 构建 Docker 镜像
echo "11. 构建 Docker 镜像..."
echo "   这可能需要 5-15 分钟，请耐心等待..."
echo "   如果你看到 Maven 下载依赖，这是正常的"

# 设置 Maven 内存选项
export MAVEN_OPTS="-Xmx1g -Xms512m"

# 构建项目
if ! mvn -DskipTests clean package -q; then
    echo "警告: 构建可能失败，尝试继续 Docker 构建..."
fi

# 构建 Docker 镜像
docker build -t time-agent:latest .

# 12. 启动服务
echo "12. 启动服务..."
docker-compose down || true
docker-compose up -d

# 13. 等待服务启动
echo "13. 等待服务启动..."
sleep 20

# 14. 检查健康状态
echo "14. 检查服务状态..."
echo ""
docker ps --format "table {{.Names}}\t{{.Status}}\t{{.Ports}}"

echo ""
echo "正在检查应用健康状态..."
for i in {1..10}; do
    if curl -s http://localhost:8080/actuator/health | grep -q '"status":"UP"'; then
        echo "✅ 应用程序健康检查: UP"
        break
    fi
    echo "等待中... ($i/10)"
    sleep 5
done

# 15. 显示部署信息
echo ""
echo "==============================================="
echo "🎉 Time-Agent 部署完成！"
echo "==============================================="
echo ""
echo "📡 服务器信息:"
echo "   公网 IP: 106.12.160.245"
echo "   内网 IP: 192.168.16.2"
echo "   操作系统: Ubuntu 22.04 LTS"
echo ""
echo "🌐 应用信息:"
echo "   API 地址: http://106.12.160.245:8080"
echo "   健康检查: http://106.12.160.245:8080/actuator/health"
echo "   Prometheus: http://106.12.160.245:8080/actuator/prometheus"
echo ""
echo "💾 数据库信息:"
echo "   数据库类型: PostgreSQL 16 + pgvector"
echo "   数据库地址: postgres:5432"
echo "   数据库名称: time_agent"
echo "   用户名: time_agent"
echo ""
echo "🤖 AI 配置:"
echo "   API 提供商: 硅基流动 (SiliconFlow)"
echo "   模型: DeepSeek V4 Flash"
echo "   API 地址: https://api.siliconflow.cn/v1"
echo ""
echo "🔧 常用命令:"
echo "   查看日志: docker-compose logs -f app"
echo "   重启应用: docker-compose restart app"
echo "   停止服务: docker-compose down"
echo "   监控资源: docker stats"
echo ""
echo "⚠️  下一步操作:"
echo "   1. 登录百度云控制台"
echo "   2. 进入服务器管理 → 防火墙/安全组"
echo "   3. 添加规则: 协议 TCP, 端口 8080, 来源 0.0.0.0/0"
echo ""
echo "📈 检测服务是否可访问:"
echo "   在本地浏览器访问: http://106.12.160.245:8080/actuator/health"
echo "   应该看到: {\"status\":\"UP\"}"
echo ""
echo "==============================================="

# 创建监控脚本
cat > monitor.sh << 'MONITOR_EOF'
#!/usr/bin/env bash
echo "=== Time-Agent 监控 ==="
echo "时间: \$(date)"
echo "应用状态: \$(curl -s http://localhost:8080/actuator/health | grep -o '"status":"[^"]*"' | cut -d'"' -f4)"
echo "容器状态:"
docker ps --format "table {{.Names}}\t{{.Status}}\t{{.RunningFor}}"
echo ""
echo "资源使用:"
docker stats --no-stream --format "table {{.Name}}\t{{.CPUPerc}}\t{{.MemUsage}}"
echo ""
MONITOR_EOF
chmod +x monitor.sh

echo "✅ 部署脚本执行完成！"
echo "完成时间: \$(date)"
EOF

# 使脚本可执行
chmod +x "$TEMP_SCRIPT"

echo "创建了部署脚本：$TEMP_SCRIPT"

# 需要用户确认是否继续
read -p "是否要上传并执行部署脚本到服务器？(y/n): " confirm
if [ "$confirm" != "y" ]; then
    echo "取消部署。"
    exit 1
fi

echo "开始上传脚本到服务器..."

# 使用 scp 上传脚本（需要 sshpass 或手动输入密码）
echo "请手动执行以下步骤："
echo ""
echo "1. 上传脚本到服务器："
echo "   scp $TEMP_SCRIPT root@106.12.160.245:/tmp/deploy.sh"
echo ""
echo "2. 登录服务器："
echo "   ssh root@106.12.160.245"
echo ""
echo "3. 在服务器上执行："
echo "   chmod +x /tmp/deploy.sh"
echo "   /tmp/deploy.sh"
echo ""
echo "或者手动复制上面的脚本内容到服务器执行。"