# Nasdaq DCA Assistant

家庭多人版国内纳指基金定投增强提醒系统。

## 功能

- 按美股收盘价计算 QQQ/NDX 回撤。
- 根据国内纳指基金净值估算日定投和追加定投可买份额。
- 支持 5%、10%、15%、20%、30% 回撤档位提醒。
- 支持用户、基金、策略、SMTP 邮箱配置。
- 每天北京时间 07:30 自动同步并发送邮件提醒。
- 前端为 Vue 3 + TypeScript H5 页面，手机优先。

## 目录

- `backend/` Spring Boot 3 + Java 17 + MyBatis-Plus 后端。
- `frontend/` Vue 3 + TypeScript + Vite 前端。
- `docker-compose.yml` MySQL、Redis、后端、前端一键启动。

## 本地启动

后端：

```powershell
cd backend
$env:JAVA_HOME="D:\workSoftWare\jdk17"
$env:Path="$env:JAVA_HOME\bin;$env:Path"
mvn spring-boot:run
```

前端：

```powershell
cd frontend
npm install
npm run dev
```

Docker：

```powershell
docker compose up -d --build
```

默认后端地址：`http://localhost:8080`。

默认前端地址：`http://localhost:5173`。

## 说明

本系统只做投资辅助分析，不构成买卖建议。国内基金实际确认净值、申购费率和到账份额以基金公司/销售平台为准。

## Alpha Vantage

后端默认启用 Alpha Vantage 日线数据源，配置位于 `backend/src/main/resources/application.yml`：

```yaml
app:
  market:
    alpha-vantage:
      enabled: true
      api-key: ${APP_ALPHA_VANTAGE_API_KEY:ZEK8MSB3NKXWCF6K}
      output-size: compact
```

生产环境建议通过环境变量 `APP_ALPHA_VANTAGE_API_KEY` 覆盖默认 key。

手动同步并触发一次提醒计算：

```powershell
Invoke-WebRequest -UseBasicParsing http://localhost:8080/api/jobs/sync-now -Method Post
```
