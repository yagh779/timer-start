# 片刻 (Timer)

[English](README.md) | 简体中文

一款离线倒计时计时器，灵感来自番茄钟工作流。使用 Kotlin Multiplatform 与 Jetpack Compose 构建，
全部界面严格遵循 [Miuix](https://github.com/compose-miuix-ui/miuix) 设计框架。

## 功能

- 支持时 / 分 / 秒三列滚轮输入的倒计时（范围 1 秒–23:59:59，24 小时制）。
- 每个计时可配置多个提醒点（最多 10 个），每个提醒点可选「距结束剩余」或「开始后已过」基准，
  并可单独设置响铃时长。
- 提醒方式：通知、铃声、震动（至少启用一种）。
- 名称即标签的可复用模板。
- 最多 5 个并行计时，支持暂停 / 继续 / 停止。
- 基于 DataStore 的纯本地持久化，无需联网。
- 主题：跟随系统 / 浅色 / 深色，并可设置默认提醒方式与默认响铃时长。
- 精确闹钟、前台提醒播放，以及设备重启后自动重新调度。
- 自绘自适应启动图标。
- 最近完成记录可删除，模板可删除。

## 技术栈

Kotlin 2.4.21 · Compose Multiplatform 1.12.0 · Miuix 0.9.4 · Android Gradle Plugin 9.5.1 ·
Gradle 9.9.0 · DataStore · kotlinx.serialization · kotlinx.datetime。

## 环境要求

- Android 9（API 28）及以上。
- ABI：arm64-v8a、armeabi-v7a。

## 构建

```bash
export JAVA_HOME="<JDK 21 或更高版本的路径>"
./gradlew :app:assembleDebug
```

调试 APK 输出于 `app/build/outputs/apk/debug/app-debug.apk`。

签名 Release 包由 GitHub Actions 工作流 `.github/workflows/android-release.yml` 构建；
推送 `v*` 标签会发布 GitHub Release。

## 模块划分

- `shared/` —— 领域模型、仓储、用例，以及 Compose（Miuix）界面。
- `app/` —— Android 集成层：依赖容器、精确闹钟调度器、广播接收器、前台提醒服务与应用入口。

## 文档

产品需求、设计、技术方案、数据模型、实施计划与测试计划见 `docs/prd/v1.0.0/`。
