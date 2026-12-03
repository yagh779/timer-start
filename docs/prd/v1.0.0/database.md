# v1.0.0 本地数据模型

> 本项目无服务端数据库；「数据库」指应用本地持久化结构。存储方案：**DataStore(Preferences) + kotlinx.serialization JSON**，单文件 `timer.preferences_pb`（DataStore 自动命名）。所有数据仅存于应用私有目录，卸载即清除。

## 1. 存储键（Preferences Keys）

| Key | 类型 | 内容 | 说明 |
|-----|------|------|------|
| `schema_version` | Int | 数据结构版本 | 首版为 `1`，用于后续结构升级迁移 |
| `templates_json` | String | `List<TimerTemplateDto>` 的 JSON | 模板库 |
| `instances_json` | String | `List<TimerInstanceDto>` 的 JSON | 运行/历史实例（含进行中） |
| `settings_json` | String | `TimerSettingsDto` 的 JSON | 全局设置 |

> 说明：数据量小（模板/实例为数十条量级），整体 JSON 读写简单可靠，无需 Room/索引。

## 2. 实体：TimerTemplate（模板）

| 字段 | 类型 | 必填 | 含义 / 约束 |
|------|------|------|-------------|
| `id` | String | 是 | UUID，模板唯一标识 |
| `name` | String | 是 | 模板名；空则回退「未命名模板」；≤30 字 |
| `tags` | List<String> | 是 | 已废弃：名称即标签，新建模板/实例恒为空（保留字段兼容旧数据） |
| `totalDurationMs` | Long | 是 | 总时长（毫秒）；`1000 ≤ x ≤ 86399000`（1s–23:59:59） |
| `alerts` | List<AlertPointDto> | 否 | 提醒点列表；≤10 个 |
| `ringMode` | RingModeDto | 是 | 模板默认提醒方式（通知/铃声/震动） |
| `ringDurationMs` | Long | 是 | 模板默认响铃时长；`1000 ≤ x ≤ 60000` |
| `createdAtEpochMs` | Long | 是 | 创建时间（UTC 毫秒） |
| `updatedAtEpochMs` | Long | 是 | 更新时间（UTC 毫秒） |

## 3. 实体：AlertPoint（提醒点，内嵌于模板/实例）

| 字段 | 类型 | 必填 | 含义 / 约束 |
|------|------|------|-------------|
| `id` | String | 是 | UUID，提醒点唯一标识 |
| `triggerType` | Enum | 是 | `REMAINING`=距结束还剩；`ELAPSED`=开始后已过 |
| `offsetMs` | Long | 是 | 偏移量（毫秒）；`0 < offsetMs < totalDurationMs`；同实例内各提醒点按换算时刻不得重合（间隔 ≥1s） |
| `ringDurationMs` | Long | 是 | 该提醒点响铃时长；`1000 ≤ x ≤ 60000` |
| `label` | String? | 否 | 可选备注（≤20 字） |

**换算规则**：
- `REMAINING`：触发时刻 = 结束时刻 − `offsetMs`。
- `ELAPSED`：触发时刻 = 开始时刻（+ 已暂停累计）+ `offsetMs`。

## 4. 实体：TimerInstance（运行实例）

| 字段 | 类型 | 必填 | 含义 / 约束 |
|------|------|------|-------------|
| `id` | String | 是 | UUID，实例唯一标识 |
| `templateId` | String? | 否 | 来源模板（从模板启动时有值；临时新建为 null） |
| `name` | String | 是 | 实例名（继承模板或编辑页名称/default「计时」） |
| `tags` | List<String> | 是 | 已废弃：名称即标签，实例继承名称，此字段恒为空 |
| `totalDurationMs` | Long | 是 | 总时长（毫秒），同模板约束 |
| `alerts` | List<AlertPointDto> | 否 | 提醒点快照（启动时定格，不随模板后续修改变化） |
| `ringMode` | RingModeDto | 是 | 提醒方式快照 |
| `startedAtEpochMs` | Long | 是 | 开始时刻（UTC 毫秒，墙钟） |
| `pausedTotalMs` | Long | 是 | 累计暂停时长（毫秒），初始 0 |
| `pausedAtEpochMs` | Long? | 否 | 进入暂停的时刻；非暂停为 null |
| `status` | Enum | 是 | `RUNNING` / `PAUSED` / `FINISHED` / `CANCELLED` |
| `firedAlertIds` | List<String> | 否 | 已触发过的提醒点 id（防重复提醒，重启恢复用） |
| `finishedAtEpochMs` | Long? | 否 | 结束/取消时刻 |
| `createdAtEpochMs` | Long | 是 | 创建时间 |

**派生值（不落库，运行时计算）**：
- 已过时间 `elapsed = (now − startedAt − pausedTotal) − (status==PAUSED ? now − pausedAt : 0)`。
- 剩余 `remaining = max(0, totalDuration − elapsed)`。
- 结束时刻 `endAt = startedAt + totalDuration + pausedTotal`。

## 5. 实体：TimerSettings（全局设置）

| 字段 | 类型 | 必填 | 默认 | 含义 |
|------|------|------|------|------|
| `themeMode` | Enum | 是 | `SYSTEM` | `SYSTEM` / `LIGHT` / `DARK` |
| `defaultRingMode` | RingModeDto | 是 | 通知+铃声开、震动关 | 新建时默认提醒方式 |
| `defaultRingDurationMs` | Long | 是 | `10000` | 新建时默认响铃时长（1–60s） |
| `schemaVersion` | Int | 是 | `1` | 与 `schema_version` 一致 |

## 6. 内嵌值对象

**RingModeDto**

| 字段 | 类型 | 含义 |
|------|------|------|
| `notification` | Boolean | 是否发通知 |
| `sound` | Boolean | 是否响铃 |
| `vibration` | Boolean | 是否震动 |

> 不变量：三者至少一个为 `true`（UI 与用例双重校验）。

## 7. 枚举

| 枚举 | 取值 | 含义 |
|------|------|------|
| `TimerStatus` | `RUNNING` / `PAUSED` / `FINISHED` / `CANCELLED` | 实例状态 |
| `AlertTriggerType` | `REMAINING` / `ELAPSED` | 提醒点基准 |
| `ThemeMode` | `SYSTEM` / `LIGHT` / `DARK` | 主题模式 |

## 8. 关系

```text
TimerTemplate 1 ──< (alerts: AlertPoint)        内嵌列表
TimerInstance 1 ──< (alerts: AlertPoint)        内嵌列表（启动时快照）
TimerTemplate 1 ──0..* TimerInstance            通过 templateId 弱引用（模板删除不影响已运行实例）
TimerSettings 1 ── (全局单例)
```

## 9. 序列化与迁移

- DTO 层（`data/serializer/*Dto.kt`）与领域模型分离，`@Serializable` 仅标注 DTO；映射函数 `toDomain()/toDto()`。
- JSON 使用 `Json { ignoreUnknownKeys = true; encodeDefaults = true }`，便于后续加字段向后兼容。
- 迁移：读取 `schema_version`；当前仅 v1。后续若结构变化，新增 `Migration_v1_v2` 并在读取时按版本升级，迁移前保留原始 JSON 备份键 `*_backup`。
- 损坏兜底：JSON 解析失败时记录日志并回退空列表/默认设置，不崩溃。

## 10. 备份策略

- `AndroidManifest` 建议 `android:allowBackup="false"`（本版），避免不同设备/版本间自动备份导致结构不一致；后续如需备份再显式配置 `dataExtractionRules`。
