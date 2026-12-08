# 节律校园 · Cadence Campus

**用一句话找教室，从预约确认走到现场核销。**

节律校园是一套可本地运行的校园服务全栈项目。学生和教师使用统一门户查课表、找场地和办理日常事务。管理员在 Web 工作台处理审批、管理指南并查看运营数据。项目适合学习怎样把 AI 助手接入 Java 业务流程。

[![MIT License](https://img.shields.io/badge/License-MIT-087f70)](LICENSE)
![Java 17](https://img.shields.io/badge/Java-17-d97706)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-4d7c0f)
![Vue 3](https://img.shields.io/badge/Vue-3-0e7490)

<p>
  <img src="docs/student-demo.png" width="49%" alt="节律校园学生端首页，本地演示" />
  <img src="docs/admin-demo.png" width="49%" alt="节律校园管理端岗位工作台，本地演示" />
</p>

上图为公开版的本地演示数据。查看[系统总体架构图](docs/architecture.png)。

## 从一句话到一笔业务单

1. **找场。** 输入时间、人数和设备需求。助手查询场地，缺少条件时继续追问。
2. **核对。** 在节律时间轴上选择时段，或在对话里核对预约卡。点击确认后，后端重新校验权限和占用冲突。
3. **核销。** 审批通过后，用二维码或短码核验凭证。学生端和管理端按同一个预约编号查询办理结果。

~~~mermaid
flowchart LR
    H5["师生端"] --> S["Spring Boot 业务服务"]
    Web["管理端"] --> S
    S --> AI["AI 检索与候选方案"]
    S --> Rules["身份、时段与确认校验"]
    Rules --> DB[("MySQL 业务记录")]
    S --> Redis[("Redis 会话与限流")]
    AI --> Guide["有效指南版本与条款锚点"]
~~~

## 可以研究哪些实现

| 场景 | 对应设计 |
| --- | --- |
| 制度问答 | 按角色、数据范围和生效期筛选指南切片。回答带版本与条款锚点。发布或撤回指南时，同事务同步知识状态。 |
| AI 办事 | 查询、预览、确认分步处理。办事确认后由业务服务执行，重复提交由幂等校验处理。 |
| 时间冲突 | 预约、排课、考试共享 5 分钟占用记录。部分重叠也能识别，首尾相接的时段可以连续使用。 |
| 教师考勤 | 根据教师实际授课课次发起签到，支持从 AI 助手进入发布页面。 |
| 双端治理 | 师生门户、运营驾驶舱、分众公告、教务审核及统计下钻共用统一的身份与数据范围。 |

## 上手可试的提示词

- **学生找场**　明天下午三点，我想找一间能容纳八人、有投影仪的空教室，优先看三教二楼。
- **制度核对**　教室预约成功后，到场需要出示什么？请把对应办事指南的原文链接一起给我。
- **教师考勤**　我要给下一节有授课安排的课发布考勤，带我打开考勤发布页面。
- **追查进度**　帮我看看我最近的预约记录，以及现在办理到哪一步。

实际返回受本地测试数据、登录身份和权限影响。

## 本地运行

需要 JDK 17、Maven 3.9+、MySQL 8.4、Node.js 22 LTS。标准模式需 Redis，单机验收可用 `dev,single-node`。

1. 在 MySQL 创建独立的验收库，字符集设为 `utf8mb4`。执行 [schema.sql](backend/src/main/resources/sql/schema.sql)，再执行 [data.sql](backend/src/main/resources/sql/data.sql)。
2. 在 `backend` 配置后端，下例使用本地验收库。

   ~~~bash
   export SPRING_PROFILES_ACTIVE=dev,single-node
   export SERVER_PORT=8082
   export CAMPUS_DB_URL='jdbc:mysql://127.0.0.1:3306/cadence_coursework?serverTimezone=Asia/Shanghai'
   export CAMPUS_DB_USER='your_user'
   export CAMPUS_DB_PASSWORD='your_local_password'
   mvn spring-boot:run
   ~~~

3. 在另一个终端进入 `frontend`，安装依赖并启动。

   ~~~bash
   npm ci
   CAMPUS_API_TARGET=http://127.0.0.1:8082 npm run dev
   ~~~

4. 浏览器打开 `http://localhost:5173/#/login`。管理端入口是 `http://localhost:5173/#/p/A01`，后端健康检查是 `http://127.0.0.1:8082/api/health`。
5. 在新库中首次启用种子管理员时，给后端设置自选的 `CAMPUS_BOOTSTRAP_TOKEN`，按 [HTTP 示例](backend/http/integration.http) 初始化。标准模式使用 `dev` profile 并连接 Redis。需要 DeepSeek 时，配置自己的 `CAMPUS_AI_API_KEY`。

也可以在 `frontend` 执行 `npm run build:tomcat`，然后在 `backend` 执行 `mvn -Pbundled-ui clean package`，构建前后端一体化 JAR。

## 验证与参与

课程交付快照在 JDK 17 下通过 **313 项 Maven 自动化测试**，覆盖考勤、指南换版、AI 固定评测、事务和数据范围校验。汇总脚本包含 63 张表的建表定义。

如果这个项目帮你理解了 **AI 如何从回答问题走到办理一笔事务**，欢迎点个 Star。欢迎在 Issue 分享你想接进校园助手的下一条业务流程，或带上页面入口、角色和复现步骤报告问题。

项目源码采用 [MIT 许可证](LICENSE)，依赖库保留各自的许可。
