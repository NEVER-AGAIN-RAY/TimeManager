#!/usr/bin/env bash

echo "=== 4GB 服务器监控工具 ==="
echo "按 Ctrl+C 退出监控"
echo "======================="

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

while true; do
    clear
    
    # 系统基本信息
    echo -e "${BLUE}=== 系统信息 ===${NC}"
    echo "主机名: $(hostname)"
    echo "IP地址: $(hostname -I | awk '{print $1}')"
    echo "运行时间: $(uptime -p)"
    
    # 内存使用
    echo -e "\n${BLUE}=== 内存使用 (4GB 总内存) ===${NC}"
    free -h | head -2
    
    # CPU 使用
    echo -e "\n${BLUE}=== CPU 使用 (2核) ===${NC}"
    echo "CPU 负载: $(uptime | awk -F'load average:' '{print $2}')"
    echo "CPU 使用率: $(top -bn1 | grep "Cpu(s)" | sed "s/.*, *\([0-9.]*\)%* id.*/\1/" | awk '{print 100 - $1"%"}')"
    
    # 磁盘使用
    echo -e "\n${BLUE}=== 磁盘使用 ===${NC}"
    df -h / | tail -1
    
    # Docker 容器状态
    echo -e "\n${BLUE}=== Docker 容器状态 ===${NC}"
    docker ps --format "table {{.Names}}\t{{.Status}}\t{{.Ports}}\t{{.RunningFor}}" 2>/dev/null || echo "Docker 未运行"
    
    # 容器资源占用
    echo -e "\n${BLUE}=== 容器资源占用 ===${NC}"
    docker stats --no-stream --format "table {{.Name}}\t{{.CPUPerc}}\t{{.MemUsage}}\t{{.NetIO}}\t{{.BlockIO}}" 2>/dev/null || echo "无容器运行"
    
    # Time-Agent 健康检查
    echo -e "\n${BLUE}=== Time-Agent 健康状态 ===${NC}"
    HEALTH_URL="http://localhost:8080/actuator/health"
    if curl -s --connect-timeout 3 $HEALTH_URL > /tmp/health.json 2>/dev/null; then
        STATUS=$(cat /tmp/health.json | grep -o '"status":"[^"]*"' | cut -d'"' -f4)
        if [ "$STATUS" = "UP" ]; then
            echo -e "${GREEN}✅ 应用程序: UP${NC}"
        else
            echo -e "${RED}❌ 应用程序: $STATUS${NC}"
        fi
    else
        echo -e "${YELLOW}⚠️  应用程序: 无法访问${NC}"
    fi
    
    # 查看应用日志的最后几行
    echo -e "\n${BLUE}=== 应用程序最近日志 ===${NC}"
    docker logs --tail=5 time-agent-app 2>/dev/null | tail -5 || echo "应用容器不存在"
    
    # 数据库连接检查
    echo -e "\n${BLUE}=== 数据库连接检查 ===${NC}"
    if docker exec time-agent-postgres pg_isready -U time_agent > /dev/null 2>&1; then
        echo -e "${GREEN}✅ PostgreSQL: 正常${NC}"
    else
        echo -e "${YELLOW}⚠️  PostgreSQL: 无法连接${NC}"
    fi
    
    echo -e "\n${YELLOW}=== 监控提示 ===${NC}"
    echo "1. 正常范围: 内存使用 ≤ 3.5GB, 磁盘使用 ≤ 80%"
    echo "2. 如果 Time-Agent Down: docker-compose restart app"
    echo "3. 如果 PostgreSQL Down: docker-compose restart postgres"
    echo "4. 查看详细日志: docker-compose logs -f"
    
    echo -e "\n${BLUE}=======================${NC}"
    echo "上次更新: $(date '+%Y-%m-%d %H:%M:%S')"
    echo -e "${BLUE}=======================${NC}"
    
    # 每 10 秒更新一次
    sleep 10
done