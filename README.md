# 一线体验官专项数据分析系统

> [!NOTE]
> 本项目按培训作业要求实现一个 Spring Boot + Vue 的工作量核定管理平台，覆盖需求导入、PM 填写、管理员催办、自动核减、统计看板和角色权限。

---

## 一、为什么要做

当前工作量核定依赖在线表格和群消息流转，开发管理员需要手工收集、催办和汇总，产品经理也难以及时看到自己负责的待填写需求。这个平台把需求录入、状态跟踪、最终核定、核减统计放到一个系统里，减少人工计算和重复催办。

> 核心目标：把“表格 + 群催办”的离散流程收敛成一个可查询、可追溯、可导出的线上流程。

| 痛点 | 平台能力 | 结果 |
| --- | --- | --- |
| 在线表格分散 | 统一需求管理 | 管理员集中查看所有需求 |
| PM 填写靠催促 | 待填写列表 + 催办记录 | 催办动作可追溯 |
| 核减手工算 | `初核工作量 - 最终工作量` 自动计算 | 降低统计错误 |
| 状态不透明 | 看板展示待填写/已填写/已核定 | 进度一眼可见 |

---

## 二、架构总览

> 前端 `10011` 代理 `/api` 到后端 `10010`，后端使用本机 Docker MySQL 与 Redis。

```mermaid
flowchart LR
    "浏览器 Vue 2 前端\nlocalhost:10011" -->|"HTTP /api"| "Spring Boot 后端\nlocalhost:10010"
    "Spring Boot 后端\nlocalhost:10010" -->|"JDBC"| "MySQL 8\n127.0.0.1:13306/yxtyg_db"
    "Spring Boot 后端\nlocalhost:10010" -->|"StringRedisTemplate"| "Redis 6\n127.0.0.1:16379"
    "开发管理员" --> "浏览器 Vue 2 前端\nlocalhost:10011"
    "产品经理" --> "浏览器 Vue 2 前端\nlocalhost:10011"
    "系统管理员" --> "浏览器 Vue 2 前端\nlocalhost:10011"
```

| 层级 | 技术 | 关键文件 |
| --- | --- | --- |
| 前端 | Vue 2.6.14、Element UI、Axios、ECharts | [yxtyg-web](file:///Users/kyrieirving/CodingProjects/一线体验官/yxtyg-web) |
| 后端 | Spring Boot 2.7.18、MyBatis-Plus、Apache POI | [yxtyg-admin](file:///Users/kyrieirving/CodingProjects/一线体验官/yxtyg-admin) |
| 数据库 | MySQL 8、InnoDB、utf8mb4 | [init.sql](file:///Users/kyrieirving/CodingProjects/一线体验官/yxtyg-admin/src/main/resources/db/init.sql) |
| 缓存 | Redis | [application.yml](file:///Users/kyrieirving/CodingProjects/一线体验官/yxtyg-admin/src/main/resources/application.yml) |

---

## 三、核心模块

> 模块按“用户权限、需求管理、核定流程、统计看板、Excel 流转”拆分，避免把业务逻辑塞进 Controller。

#### [NEW] `yxtyg-admin/src/main/java/com/example/yxtyg/service/WorkloadDemandService.java`

职责：需求 CRUD、角色过滤、Excel 导入导出、催办审计、提交最终工作量。

```java
/**
 * Submits final workload and moves the demand to FILLED.
 *
 * @param id demand id
 * @param finalWorkload final workload
 * @param userId current user id
 * @param role current role
 * @return updated demand
 */
public WorkloadDemand submitFinal(Long id, BigDecimal finalWorkload, Long userId, String role)
```

#### [NEW] `yxtyg-admin/src/main/java/com/example/yxtyg/service/WorkloadAmountCalculator.java`

职责：封装核减计算，避免 Controller 或前端重复实现。

```java
/**
 * Calculates reduction workload as initial workload minus final workload.
 *
 * @param initialWorkload product manager's initial work effort, in person-days
 * @param finalWorkload product manager's final verified work effort, in person-days
 * @return reduction workload with two decimal places
 */
public static BigDecimal calculateReduction(BigDecimal initialWorkload, BigDecimal finalWorkload)
```

#### [NEW] `yxtyg-web/public/app.js`

职责：登录态、角色菜单、看板图表、需求表格、上传下载和弹窗表单。

---

## 四、数据库设计

> 三张表覆盖作业验收：用户角色、需求核定、催办追踪。

```sql
CREATE TABLE IF NOT EXISTS workload_demand (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '需求主键',
  requirement_name VARCHAR(128) NOT NULL COMMENT '需求名称',
  requirement_description TEXT COMMENT '需求描述',
  product_manager_id BIGINT NOT NULL COMMENT '产品经理用户ID',
  product_manager_name VARCHAR(64) NOT NULL COMMENT '产品经理姓名',
  business_system VARCHAR(64) NOT NULL COMMENT '归属系统',
  initial_workload DECIMAL(10,2) NOT NULL COMMENT '初核工作量，人天',
  initial_amount DECIMAL(12,2) NOT NULL COMMENT '初核金额，元',
  final_workload DECIMAL(10,2) DEFAULT NULL COMMENT '最终核定工作量，人天',
  reduction_workload DECIMAL(10,2) DEFAULT NULL COMMENT '核减工作量，人天，初核工作量减最终核定工作量',
  status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT '需求状态：PENDING待填写/FILLED已填写/APPROVED已核定',
  reminder_count INT NOT NULL DEFAULT 0 COMMENT '催办次数',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作量核定需求表';
```

---

## 五、端到端时序

> 典型流程是开发管理员导入需求，产品经理填写最终工作量，管理员核定并导出结果。

```mermaid
sequenceDiagram
    participant Dev as "开发管理员"
    participant Web as "Vue 前端"
    participant API as "Spring Boot API"
    participant DB as "MySQL"
    participant PM as "产品经理"

    Dev->>Web: 上传 Excel 模板
    Web->>API: POST /api/demands/import
    API->>DB: 校验产品经理并写入 PENDING 需求
    PM->>Web: 登录查看本人待填写需求
    Web->>API: GET /api/demands
    API->>DB: 按 product_manager_id 过滤
    PM->>Web: 填写最终核定工作量
    Web->>API: POST /api/demands/{id}/final
    API->>DB: 写入 final_workload、reduction_workload、FILLED
    Dev->>Web: 点击核定并导出
    Web->>API: POST /api/demands/{id}/approve
    API->>DB: 更新 APPROVED
```

---

## 六、实施节奏

| 阶段 | 内容 | 预估工作量 | 优先级 |
| --- | --- | --- | --- |
| 1 | 后端骨架、表结构、种子数据 | 0.5 天 | 🔴 |
| 2 | 需求 CRUD、PM 填写、核减计算 | 0.5 天 | 🔴 |
| 3 | Excel 模板、导入、导出 | 0.5 天 | 🔴 |
| 4 | Vue 页面、看板、角色菜单 | 0.5 天 | 🟡 |
| 5 | 催办记录、用户管理、验证脚本 | 0.5 天 | 🟢 |

---

## 七、决策记录

| 决策项 | 结论 | 原因 |
| --- | --- | --- |
| 前端形态 | Vue 2 + Node 静态服务代理 | 作业要求 Vue，启动速度比完整脚手架更快 |
| 权限方式 | 登录后请求头传 `X-User-Id` / `X-Role` | 作业原型足够，便于演示角色视图 |
| 数据库端口 | `127.0.0.1:13306` | 复用本地已运行 Docker MySQL |
| 初核单价 | `1000 元/人天` | PDF 未给固定单价，先放配置项 `yxtyg.unit-price` |

---

## 八、启动与验证

> [!IMPORTANT]
> 后端会自动创建 `yxtyg_db` 并初始化表和演示数据，前提是本地 MySQL 容器 `127.0.0.1:13306` 可访问，root 密码为 `123456`。

```bash
make test
make install-web
make backend
make frontend
```

访问：

```text
http://localhost:10011
```

演示账号：

| 角色 | 用户名 | 密码 |
| --- | --- | --- |
| 系统管理员 | `admin` | `admin123` |
| 开发管理员 | `dev` | `dev123` |
| 产品经理 | `pm_zhang` | `123456` |
| 产品经理 | `pm_li` | `123456` |

自动化测试：

```bash
cd yxtyg-admin
mvn test
```

手动验证：

| 场景 | 操作 | 预期结果 |
| --- | --- | --- |
| PM 视图 | `pm_zhang` 登录 | 只看到张产品负责的需求 |
| 填写核定 | 对待填写需求输入最终工作量 | 状态变为已填写，核减自动计算 |
| 管理员催办 | `dev` 登录后点击催办 | 催办次数加 1，催办记录出现 |
| Excel 导入 | 下载模板后上传 | 合法数据入库，错误行显示原因 |
| 核算导出 | 点击导出 | 下载 `核算结果.xlsx` |
