#!/usr/bin/env bash
set -e

echo "=== 4GB 服务器专用部署脚本 ==="
echo "适用于 2核4G 配置的百度云服务器"
echo "=============================="

# 检查是否 root
if [[ $EUID -ne 0 ]]; then
   echo "请用 root 用户运行此脚本" 
   exit 1
fi

# 记录执行时间
START_TIME=$(date +%s)

# 1. 安装必要软件
echo "1. 安装必要软件..."
apt update
apt install -y \
    apt-transport-https \
    ca-certificates \
    curl \
    software-properties-common \
    git \
    maven \
    vim

# 2. 安装 Docker （如果还没装）
if ! command -v docker &> /dev/null; then
    echo "2. 安装 Docker..."
    curl -fsSL https://download.docker.com/linux/ubuntu/gpg | apt-key add -
    add-apt-repository "deb [arch=amd64] https://download.docker.com/linux/ubuntu $(lsb_release -cs) stable"
    apt update
    apt install -y docker-ce
    usermod -aG docker root
else
    echo "2. Docker 已安装"
fi

# 3. 安装 Docker Compose
if ! command -v docker-compose &> /dev/null; then
    echo "3. 安装 Docker Compose..."
    curl -L "https://github.com/docker/compose/releases/latest/download/docker-compose-$(uname -s)-$(uname -m)" -o /usr/local/bin/docker-compose
    chmod +x /usr/local/bin/docker-compose
else
    echo "3. Docker Compose 已安装"
fi

# 4. 创建项目目录
echo "4. 创建项目目录..."
mkdir -p /opt/time-agent
cd /opt/time-agent

# 5. 检查是否有代码
if [ ! -f "pom.xml" ]; then
    echo "5. 克隆代码..."
    git clone https://github.com/NEVER-AGAIN-RAY/TimeManager.git .
else
    echo "5. 代码已存在，更新..."
    git pull
fi

# 6. 配置 .env 文件
echo "6. 配置环境变量..."
if [ ! -f ".env" ]; then
    cp deploy/.env.server.example .env
    echo ""
    echo "==============================================="
    echo "请配置 .env 文件中的以下关键信息："
    echo "1. TIME_AGENT_AI_API_KEY = 你的模型 API Key"
    echo "2. TIME_AGENT_CHAT_MODEL = 例如 deepseek-chat / deepseek-reasoner / 其他模型名"
    echo "3. TIME_AGENT_AI_BASE_URL = 服务商地址（默认可用 https://api.deepseek.com）"
    echo "4. POSTGRES_PASSWORD = 数据库密码"
    echo "5. SPRING_DATASOURCE_PASSWORD = 同上"
    echo ""
    echo "运行命令编辑： nano .env"
    echo "按 Ctrl+X, Y, Enter 保存"
    echo "==============================================="
    read -p "编辑完成后按回车继续..."
else
    echo "6. .env 文件已存在"
fi

# 7. 使用 4GB 优化的 docker-compose 配置
echo "7. 复制 4GB 优化的 docker-compose 配置..."
cp docker-compose-4gb-optimized.yml docker-compose.yml

# 8. 构建 Docker 镜像
echo "8. 构建 Docker 镜像..."
echo "这可能需要 5-15 分钟，请耐心等待..."
docker build -t time-agent:latest .

# 9. 启动服务
echo "9. 启动服务..."
docker-compose up -d

# 10. 等待服务启动
echo "10. 等待服务启动..."
sleep 15

# 11. 检查服务状态
echo "11. 检查服务状态..."
echo ""
docker ps
echo ""

# 12. 健康检查
echo "12. 健康检查..."
HEALTH_CHECK=$(curl -s http://localhost:8080/actuator/health | grep -o '"status":"UP"' || echo "NOT_UP")

if [ "$HEALTH_CHECK" = '"status":"UP"' ]; then
    echo "✅ 部署成功！服务正常运行"
    echo ""
    echo "==============================================="
    echo "🎉 恭喜！Time-Agent 已成功部署到你的 2核4G 服务器"
    echo ""
    echo "📊 服务信息："
    echo "   应用程序: http://<你的服务器IP>:8080/actuator/health"
    echo "   接口文档: http://<你的服务器IP>:8080/api/v1/schedules/1?day=2024-12-01"
    echo "   内存分配: Java应用 1.5GB, PostgreSQL 1.5GB"
    echo ""
    echo "📝 常用命令："
    echo "   查看日志: docker-compose logs -f app"
    echo "   重启应用: docker-compose restart app"
    echo "   停止服务: docker-compose down"
    echo "   升级代码: git pull && docker build -t time-agent:latest . && docker-compose up -d"
    echo ""
    echo "🛡️ 注意：记得在百度云安全组放行 8080 端口"
    echo "==============================================="
else
    echo "❌ 健康检查失败，请查看日志："
    docker-compose logs --tail=50 app
fi

END_TIME=$(date +%s)
ELAPSED=$((END_TIME - START_TIME))
echo ""
echo "部署总耗时: ${ELAPSED} 秒"