# v1.0.0 技术开发文档

> 本文档聚焦「如何实现」（技术架构、数据模型、接口设计）。
> 功能需求 → `prd.md`　　界面设计 → `design.md`　　时间排期 → `plan.md`　　表/字段 → `database.md`

---

## 0. 项目现状审查

- [x] 已读取项目目录结构，了解整体组织方式：项目根为独立目录 `com.timer.start/`（位于空工作区 `vibe-coding` 内），当前仅有 `docs/prd/` 规划文档，无既有业务代码，非 git 仓库。
- [x] 已确认实际技术栈：见 §1.2 版本锁定；以真实参考工程 `github-work/AppMarket`（KMP + miuix）为骨架范式。
- [x] 已读取核心入口文件和主要业务模块：参考工程 `App.kt`、`MarketScaffold.kt`、`AboutScreen.kt`、`ProjectConfig.kt`、各 `build.gradle.kts`。
- [x] 已确认现有数据模型：无（本项目从零）。
- [x] 已了解命名/组织：包名 `com.timer.start`；多模块分层；Kotlin 官方代码风格。
- [x] 本次方案与现有架构无冲突（绿地项目）。

---

## 1. 架构概览

### 1.1 当前架构

绿地项目。采用 **Kotlin Multiplatform（仅 Android 目标）+ Jetpack Compose（经 compose-multiplatform）+ miuix 0.9.4** 的客户端架构，双模块：

```
:app        Android 应用壳（MainActivity / Application / 前台服务 / 闹钟/广播接收器 / 资源 / 清单）
:shared     KMP 共享层（domain 模型与用例、data 仓储、ui 组合、viewmodel、di）
            commonMain：纯 Kotlin + Compose + miuix，无 Android API
            androidMain：DataStore 仓储实现、Android 平台桥接
```

依赖方向：`:app` → `:shared`；`:shared` 内 `ui → viewmodel → domain ← data`。

**当前技术栈（锁定版本，均来自本机 Gradle 缓存，避免联网拉取失败）**：

- 语言：Kotlin `2.4.21`（`kotlin-gradle-plugin` 缓存 2.4.21）；Compose Compiler 插件随 Kotlin 版本 `2.4.21`。
- UI 框架：JetBrains Compose Multiplatform `1.12.2`（缓存 `org.jetbrains.compose.runtime/runtime:1.12.2`；miuix 0.9.4 依赖 `org.jetbrains.compose.foundation:foundation:1.12.0`，向上兼容）。
- UI 组件库：miuix `0.9.4`（`top.yukonga.miuix.kmp:miuix-ui` / `miuix-squircle` / `miuix-icons` / `miuix-core`，均含 `-android` 变体；模块元数据要求 Gradle `9.7.1`）。
- 构建：Android Gradle Plugin `9.5.1`（缓存），Gradle Wrapper `9.7.1`，KMP 库插件 `com.android.kotlin.multiplatform.library`（AGP 内置）。
- JDK：项目 toolchain `21`（经 foojay-resolver 自动获取；本机仅装 JDK 25，需联网由 foojay 拉取 21）。
- 关键库：kotlinx-coroutines、kotlinx-serialization-json、kotlinx-datetime、koin（DI）、androidx.datastore-preferences、androidx.lifecycle（viewmodel/runtime-compose）。
- 存储：DataStore(Preferences) + kotlinx.serialization JSON（无 Room）。
- 目标：`minSdk 28`、`targetSdk 37`、`compileSdk 37`；ABI `arm64-v8a` + `armeabi-v7a`；无 `INTERNET` 权限。

> 版本对齐说明：若 `compose-multiplatform 1.12.2` 与 miuix 0.9.4 解析冲突，回退到 miuix `0.9.4-rc01`（参考工程使用）或 compose `1.12.0`，以实际能构建通过为准，并在此登记最终版本。

### 1.2 本次变更

全部为新增。落地 `S1–S5` 的完整客户端：倒计时/多提醒点、多并行计时与可靠提醒、模板（名称即标签）、图标、设置与本地持久化。

---

## 2. 技术方案

### 2.1 方案对比

| 方案 | 优点 | 缺点 | 适用性 |
|------|------|------|--------|
| A. 单 Android 模块 + androidx compose + miuix | 结构最简单 | miuix 是 KMP 库，混用 `org.jetbrains.compose.*` 与 androidx 依赖有重复类/版本冲突风险 | 低 |
| B. KMP（`:shared` 仅 Android 目标）+ `:app`；miuix 走 KMP 变体 | 与 miuix 发布形态一致、依赖解析干净；分层清晰易维护 | 构建配置略多 | **选 B** |
| C. 4 模块（domain/data/app:shared/app:android，照抄参考工程） | 分层最细 | 对小型 App 过重 | 中 |

**结论**：选 **B**，在 `:shared` 内部用包级分层（domain/data/ui/viewmodel/di）保证可维护，避免过度拆分。

### 2.2 详细设计

#### 2.2.1 领域模型（`:shared` `com.timer.start.domain.model`）

- `TimerTemplate`：模板（可复用配置）。
- `TimerInstance`：运行实例（持久化进行中状态）。
- `AlertPoint`：提醒点（基准 + 偏移 + 响铃时长）。
- 枚举：`TimerStatus { RUNNING, PAUSED, FINISHED, CANCELLED }`、`AlertTriggerType { REMAINING, ELAPSED }`、`ThemeMode { SYSTEM, LIGHT, DARK }`。
- `RingMode`：`data class RingMode(val notification: Boolean, val sound: Boolean, val vibration: Boolean)`。
- `TimerSettings`：全局默认（themeMode、默认 RingMode、默认响铃时长）。

字段级定义见 `database.md`。

#### 2.2.2 仓储与用例（`:shared` `domain` / `data`）

- `TimerRepository`（接口，commonMain）：
  - `templates: Flow<List<TimerTemplate>>`；`instances: Flow<List<TimerInstance>>`
  - `upsertTemplate(t)` / `deleteTemplate(id)` / `saveInstance(i)` / `deleteInstance(id)`
- `SettingsRepository`：`settings: Flow<TimerSettings>`、`update(transform)`。
- `TimerScheduler`（接口，domain 定义，app 实现）：`schedule(instance)` / `cancel(instanceId)` / `cancelAll()`；用于把提醒点交给 Android 精确闹钟。
- 用例（`usecase`）：`CreateTimerUseCase`（校验 + 生成实例 + 启动调度）、`PauseTimerUseCase`、`ResumeTimerUseCase`、`StopTimerUseCase`、`SaveTemplateUseCase`、`LaunchTemplateUseCase`、`ValidateTimerConfigUseCase`。校验逻辑集中在 `ValidateTimerConfigUseCase`，供 UI 与领域复用。

#### 2.2.3 状态与计时计算

- 实例持久化字段包含 `startedAtEpochMs`、`pausedTotalMs`、`pausedAtEpochMs`（暂停中非空）。
- 剩余时间 = `totalDurationMs - elapsed`，其中 `elapsed = (now - startedAt - pausedTotal) - (暂停中 ? now - pausedAt : 0)`；结束时刻 = `startedAt + totalDuration + pausedTotal`。
- 提醒点触发时刻按基准换算：`REMAINING` → 结束时刻 - offset；`ELAPSED` → `startedAt + pausedTotal + offset`。
- 前台 UI 用 `LaunchedEffect`/`produceState` 每 1s 重算并触发到期提醒（前台兜底）；后台/锁屏由 `AlarmManager` 精确闹钟兜底。

#### 2.2.4 前台服务与闹钟（`:app` `com.timer.start.service` / `platform`）

- `TimerForegroundService`：`startForeground`，持久通知展示进行中数量与最近到期计时；持有 `TimerRepository` 观察运行实例，负责排程/取消闹钟；到达提醒点时前台弹 D05（若在前台）并触发铃声/震动。
- `AndroidTimerScheduler`（实现 `TimerScheduler`）：用 `AlarmManager.setExactAndAllowWhileIdle(RTC_WAKEUP, triggerAt, PendingIntent)` 为每个提醒点排程；PendingIntent 指向 `AlarmReceiver`（携带 instanceId + alertId）。
- `AlarmReceiver`：接收闹钟 → 启动服务/发高优先级通知（含 FullScreenIntent）→ `AlertRingController` 按 `RingMode` 播放铃声（`Ringtone`/`MediaPlayer`）与震动（`Vibrator`）持续 `ringDurationMs`。
- `BootReceiver`：`BOOT_COMPLETED` → 读取 `RUNNING` 实例，重算并重排闹钟、重启前台服务。
- Android 12+ 需 `SCHEDULE_EXACT_ALARM`/`USE_EXACT_ALARM`；Android 13+ 需 `POST_NOTIFICATIONS` 运行时请求；降级策略：无精确闹钟权限时用非精确闹钟并提示。

#### 2.2.5 UI 与导航（`:shared` `com.timer.start.ui`）

- `MiuixTheme` 包裹根；`ThemeController(ColorSchemeMode)` 由设置驱动（跟随系统/浅/深）。
- 轻量导航：`sealed interface Screen { Home; Editor(templateId?); Timer(instanceId); Templates; Settings; About }`，用 `mutableStateListOf<Screen>` 作返回栈，避免引入导航库依赖。
- 页面：`HomeScreen / EditorScreen / TimerScreen / TemplatesScreen / AlertScreen / SettingsScreen / AboutScreen`，对应 design.md 的 D01–D07。
- 组件：`TimerCard / DurationPicker / AlertPointRow / TagChips / RingModeSection / EmptyState`。
- ViewModel：`HomeViewModel / EditorViewModel / TimerViewModel / TemplatesViewModel / SettingsViewModel / AlertViewModel`（`androidx.lifecycle.ViewModel`，Koin 注入仓储与用例）。

#### 2.2.6 DI（Koin）

- `sharedModule`（commonMain）：仓储绑定、用例、各 ViewModel。
- `platformModule`（androidMain / app）：`TimerScheduler`→`AndroidTimerScheduler`、DataStore 提供者。
- `:app` 的 `TimerApplication` 中 `startKoin { modules(sharedModule, platformModule) }`。

### 2.3 实现约束与验证入口

| 需求 ID | 模块/代码入口 | 关键算法与选择理由 | 接口契约（含错误） | 不变量 | 数据流/副作用 | 验证入口 |
|---------|---------------|--------------------|--------------------|--------|---------------|----------|
| S1/F1–F5 | `EditorScreen`、`ValidateTimerConfigUseCase`、`TimerScreen` | 时/分/秒滚轮→毫秒；剩余=总-已过；暂停冻结 | 校验失败返回 `ConfigError`（时长≤0/提醒点越界/重合/无提醒方式/名称超长/模板名称重复） | 总时长 1s–23:59:59；提醒点 0<offset<total | 编辑→校验→生成实例→启动调度 | test.md §2.1 校验用例 |
| S2/F6–F8 | `TimerForegroundService`、`AndroidTimerScheduler`、`BootReceiver` | 精确闹钟 + 前台服务保活；重启重算 | 超过 5 个并行返回 `LimitReached` | 并行 ≤5；重启后 RUNNING 恢复 | 仓储变更→服务观察→排程/取消 | test.md §3.2 后台/重启用例 |
| S3/F9–F11 | `TemplatesScreen`、`SaveTemplateUseCase` | 模板=实例配置快照；模板名称唯一 | 模板名空→默认「未命名模板」 | 名称即标签、不可重复、1–30 字 | 编辑→保存模板→列表刷新 | test.md §3.3 |
| S4/F12 | `res/drawable/ic_launcher_foreground.xml` 等 | 自适应图标 | — | 主体在安全区 | — | 桌面图标目测 |
| S5/F13–F15 | `SettingsScreen`、`SettingsRepository` | 主题控制器；默认值带出 | — | 至少一种提醒方式 | 设置→持久化→新建带出 | test.md §3.5 |

性能目标：冷启动 ≤2s、5 并行流畅、前台误差 ≤1s；测量前不声称达标。

### 2.4 界面层级到实现的映射（有 UI）

| 页面/节点 ID | 设计职责 | 实际组件/文件 | 输入与事件契约 | 状态归属 | 复用/差异及理由 |
|--------------|----------|---------------|----------------|----------|-----------------|
| D01-home | 进行中+快速开始 | `ui/screen/home/HomeScreen.kt` + `HomeViewModel` | instances、recentTemplates；新建/进入/启动 | HomeViewModel | 复用 TimerCard |
| D02-editor | 表单编辑 | `ui/screen/editor/EditorScreen.kt` + `EditorViewModel` | 草稿、校验；保存/保存模板 | EditorViewModel | 复用 DurationPicker/AlertPointRow/TagChips/RingModeSection |
| D03-templates | 模板库 | `ui/screen/templates/TemplatesScreen.kt` + `TemplatesViewModel` | templates；启动/编辑/删除 | TemplatesViewModel | 复用 TimerCard 变体 |
| D04-timer | 计时详情 | `ui/screen/timer/TimerScreen.kt` + `TimerViewModel` | instance、alerts；暂停/结束 | TimerViewModel | 圆环用 ProgressIndicator |
| D05-alert | 到点提醒 | `ui/screen/alert/AlertScreen.kt` + `AlertViewModel` | alert 内容；停止/查看 | AlertViewModel | 前台页面 + 服务通知双通道 |
| D06-settings | 设置 | `ui/screen/settings/SettingsScreen.kt` + `SettingsViewModel` | settings；修改 | SettingsViewModel | miuix preference |
| D07-about | 关于 | `ui/screen/about/AboutScreen.kt` | 版本/许可 | 无 | 只读 |

---

## 3. 文件变更清单

### 新增文件

| 文件路径 | 说明 |
|---------|------|
| `settings.gradle.kts` | 模块声明 `:app`、`:shared`；仓库配置 |
| `build.gradle.kts` | 根构建，插件版本声明（apply false） |
| `gradle.properties` | JVM 参数、AndroidX、KMP 配置 |
| `gradle/libs.versions.toml` | 版本目录（锁定 §1.1 版本） |
| `gradle/wrapper/gradle-wrapper.properties` | Gradle 9.7.1 |
| `buildSrc/build.gradle.kts`、`buildSrc/src/main/kotlin/ProjectConfig.kt` | 集中 App 名/包名/版本/SDK 配置 |
| `app/build.gradle.kts` | Android 应用模块配置 |
| `app/src/main/AndroidManifest.xml` | 权限、Activity、Service、Receiver 声明 |
| `app/src/main/kotlin/com/timer/start/MainActivity.kt` | 承载 Compose 根与主题 |
| `app/src/main/kotlin/com/timer/start/TimerApplication.kt` | 初始化 Koin、通知渠道、启动服务 |
| `app/src/main/kotlin/com/timer/start/service/TimerForegroundService.kt` | 前台服务：观察实例、排程、提醒 |
| `app/src/main/kotlin/com/timer/start/platform/AndroidTimerScheduler.kt` | 精确闹钟实现 |
| `app/src/main/kotlin/com/timer/start/platform/AlertRingController.kt` | 铃声/震动播放与时长控制 |
| `app/src/main/kotlin/com/timer/start/receiver/AlarmReceiver.kt` | 闹钟触发接收 |
| `app/src/main/kotlin/com/timer/start/receiver/BootReceiver.kt` | 开机恢复 |
| `app/src/main/res/...`（drawable/mipmap/values） | 图标、主题、字符串、颜色 |
| `shared/build.gradle.kts` | KMP 库配置（Android 目标） |
| `shared/src/commonMain/kotlin/com/timer/start/domain/model/*.kt` | 领域模型与枚举 |
| `shared/src/commonMain/kotlin/com/timer/start/domain/repository/*.kt` | 仓储/调度接口 |
| `shared/src/commonMain/kotlin/com/timer/start/domain/usecase/*.kt` | 用例与校验 |
| `shared/src/commonMain/kotlin/com/timer/start/data/repository/*.kt` | 仓储实现 |
| `shared/src/commonMain/kotlin/com/timer/start/data/serializer/*.kt` | JSON 序列化模型 |
| `shared/src/androidMain/kotlin/com/timer/start/data/datastore/*.kt` | DataStore 提供者与实现 |
| `shared/src/commonMain/kotlin/com/timer/start/ui/navigation/*.kt` | Screen 定义与导航栈 |
| `shared/src/commonMain/kotlin/com/timer/start/ui/theme/*.kt` | 主题包装与 ThemeController |
| `shared/src/commonMain/kotlin/com/timer/start/ui/screen/{home,editor,templates,timer,alert,settings,about}/*.kt` | 七个页面 |
| `shared/src/commonMain/kotlin/com/timer/start/ui/component/*.kt` | 复用组件 |
| `shared/src/commonMain/kotlin/com/timer/start/viewmodel/*.kt` | 各 ViewModel |
| `shared/src/commonMain/kotlin/com/timer/start/di/*.kt` | Koin 模块 |

### 改动文件

| 文件路径 | 改动内容 |
|---------|---------|
| 无 | 绿地项目，全部新增 |

### 删除文件

| 文件路径 | 原因 |
|---------|------|
| 无 | — |

---

## 4. 数据模型

本版无数据库迁移（首次建库）。核心变化：新增模板、运行实例、提醒点与全局设置的本地持久化结构，采用 DataStore(Preferences) + kotlinx.serialization JSON 存储。

> 表/字段级说明（实体、字段含义、枚举值、存储键、序列化与恢复）→ `database.md`

---

## 5. 接口影响清单

本项目为纯客户端、无后端、无网络接口。

### 5.1 新增接口 / 5.2 改动接口 / 5.3 删除接口

无（不申请 `INTERNET` 权限）。客户端内部仅通过 `TimerRepository` / `SettingsRepository` / `TimerScheduler` 三个本地接口协作，契约见 §2.2。

---

## 6. 验证入口

- 构建：`./gradlew :app:assembleDebug`。
- 安装：`adb -s cf806a6e install -r app/build/outputs/apk/debug/app-debug.apk`。
- 自测与验收：见 `test.md`（功能清单对应 §2、验收用例 §3）。
- UI 对照：`design.md#d01-home` 至 `#d07-about` 与各页面组件 ID。

---

## 7. 数据库变更

无既有数据库。首次版本建立 DataStore 文件 `timer.preferences_pb`，存储键见 `database.md`；迁移策略预留 `schemaVersion` 字段，后续结构变更时按版本升级并保证旧数据可读。恢复方式：应用内无导出，卸载清除；备份随系统 `allowBackup` 配置（本版建议关闭自动备份以避免误迁移，见 database.md）。

---

## 8. 部署考虑

- 环境：本机 JDK 25 + foojay 拉取 toolchain 21；Gradle Wrapper 9.7.1；依赖主要来自本机缓存。
- 数据迁移：无（首版）。
- 回滚：保留上一版 APK 即可回退；本地数据结构带 `schemaVersion`。
- 签名：调试包使用 debug 签名；发布包需使用人提供正式签名（本版目标是真机调试安装）。
