# v1.0.0 开发计划

> 本文档聚焦「何时做、谁来做」（任务拆解、时间线、里程碑、风险）。
> 技术架构 / 数据模型 / 接口设计 → `dev.md`　　功能需求 → `prd.md`

---

## 版本状态

**状态**: 草案（等待使用人评审确认后转「已确认 / 开发中」）

**版本目标**：
- 交付可安装于 Android 9+ 真机的「片刻」计时器 App，覆盖 S1–S5 全部 P0 功能。
- 界面严格遵循 miuix 规范，自绘自适应图标。
- 通过当前 adb 设备（Android 9 / API 28）安装与验收。

---

## 版本规划

```
v1.0.0-alpha  ──▶  v1.0.0-beta   ──▶  v1.0.0-stable
     │                  │                   │
     │                  │                   └── 真机验收通过、文档回填
     │                  │
     │                  └── 全量 UI + 提醒/前台服务/闹钟可用
     │
     └── 工程骨架 + 领域/数据层可编译
```

---

## 任务分解

> 任务状态：待办 | 进行中 | 已完成 | 已取消。负责人默认 `@lead`（AI 主导实现），需使用人确认的事项标注 `@user`。

### 阶段 0：准备与确认（0.5–1d）

- [ ] 任务 0-1 `@user` 确认品牌主色与图标意象（见 prd Q1/Q 与 design 待定项） `0.5d`
- [ ] 任务 0-2 `@lead` 初始化工程骨架：`settings.gradle.kts`、`build.gradle.kts`、`gradle.properties`、`libs.versions.toml`、Gradle Wrapper 9.7.1、`buildSrc/ProjectConfig.kt`、`:app` 与 `:shared` 模块 `1d`
- [ ] 任务 0-3 `@lead` 跑通最小 Compose + miuix 页面（验证依赖解析与 toolchain 21） `0.5d`

### 阶段 1：领域与数据（2d）

- [ ] 任务 1-1 `@lead` 领域模型、枚举、内嵌值对象（domain/model） `0.5d`
- [ ] 任务 1-2 `@lead` 校验用例 `ValidateTimerConfigUseCase`（时长/提醒点/标签/提醒方式/并行上限） `0.5d`
- [ ] 任务 1-3 `@lead` DataStore 仓储与 DTO 序列化（templates/instances/settings） `1d`
- [ ] 任务 1-4 `@lead` Koin DI 装配 `0.5d`

### 阶段 2：界面（5–6d）

- [ ] 任务 2-1 `@lead` 主题包装 + 轻量导航 + 公共组件骨架 `0.5d`
- [ ] 任务 2-2 `@lead` D01 首页（进行中卡片、空/上限态、快速开始、最近模板） `1d`
- [ ] 任务 2-3 `@lead` D02 新建/编辑计时（DurationPicker、AlertPointRow、TagChips、RingModeSection、保存分流） `1.5d`
- [ ] 任务 2-4 `@lead` D03 模板库（标签筛选、启动/编辑/删除、FAB、空态） `1d`
- [ ] 任务 2-5 `@lead` D04 计时详情（圆环进度、剩余时间、提醒点时间轴、控制） `1d`
- [ ] 任务 2-6 `@lead` D05 到点提醒 + D06 设置 + D07 关于 `1d`

### 阶段 3：提醒与系统集成（2.5d）

- [ ] 任务 3-1 `@lead` `TimerForegroundService`（观察实例、常驻通知、前台弹提醒） `1d`
- [ ] 任务 3-2 `@lead` `AndroidTimerScheduler` + `AlarmReceiver`（精确闹钟/PendingIntent） `1d`
- [ ] 任务 3-3 `@lead` `AlertRingController`（铃声/震动，按时长停止） + 通知渠道 `0.5d`
- [ ] 任务 3-4 `@lead` `BootReceiver` 重启恢复 + 权限降级提示 `0.5d`

### 阶段 4：构建、测试与收尾（2d）

- [ ] 任务 4-1 `@lead` 构建修复：`./gradlew :app:assembleDebug` 通过 `0.5d`
- [ ] 任务 4-2 `@lead` 真机安装 + 按 `test.md` 执行开发自测与验收用例 `1d`
- [ ] 任务 4-3 `@lead` 回填 test.md 执行记录、CHANGELOG，更新版本状态 `0.5d`

---

## 风险与依赖

| 风险 | 影响 | 缓解措施 |
|------|------|----------|
| miuix / compose / Kotlin / AGP 版本解析冲突（KMP 变体） | 高 | 优先使用本机缓存版本组合（§dev 1.1）；冲突时回退 miuix `0.9.4-rc01` + compose `1.12.0`；先在任务 0-3 打通最小页面再全量开发 |
| 本机仅 JDK 25，toolchain 21 需 foojay 联网拉取 | 中 | 确认网络可用；失败则改用已安装 JDK 或调整 toolchain 至可用版本并登记 |
| 后台/锁屏提醒在国产 ROM 上被清理 | 中 | 前台服务 + 精确闹钟 + 权限引导；真机（API 28）重点验证 |
| Android 12+ 精确闹钟/通知权限受限 | 中 | 声明 `USE_EXACT_ALARM`/`SCHEDULE_EXACT_ALARM`、运行时请求 `POST_NOTIFICATIONS`，降级提示 |
| 多计时并行时前台服务与 WakerLock 复杂度 | 中 | 单服务统一管理实例列表，一个持久通知聚合；并行上限 5 |
| 品牌主色/图标意象未定 | 低 | 阶段 0 先与使用人确认，未定则用默认主题色 + 中性图标 |
| 计时精度与墙钟/重启误差 | 低 | 以 `startedAt` 墙钟 + 精确闹钟计；重启按墙钟重算 |

---

## 里程碑验收

- **alpha**：工程可编译、最小 miuix 页面在真机显示；领域模型与仓储单测雏形通过。
- **beta**：S1–S3、S5 全量 UI 可用，前台计时与提醒闭环跑通。
- **stable**：S2 后台/锁屏/重启提醒通过；S4 图标到位；`test.md` 验收用例全绿。
