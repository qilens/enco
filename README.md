# Enco

A minimalist native Android companion & listening-time management app for **OPPO Enco X3**.

## Features (v1.0.1)

- **LIVE**: Real-time left/right/case battery monitoring, 3-way noise control (降噪 · 关闭 · 通透) with 4 ANC depth modes (深度 · 中度 · 轻度 · 智能) & 强化人声, 360° Spatial Audio (关闭 · 固定 · 头部跟踪), and Dual-Connect host device management over native Bluetooth RFCOMM.
- **STATS**: Automatic background listening-time & volume-distribution tracking (`AudioDeviceCallback` + `AudioPlaybackCallback` + Room DB) with `Today · 7D · 30D · 1Y · All` ranges and merged session timelines.
- **STYLE**: Official 5 Dynaudio acoustic presets (至臻原音 · 高清解析 · 纯享人声 · 澎湃低音 · 丹拿特调) plus user-creatable 6-band custom EQ slots synced directly to the earbuds.
- **Themes**: 6 built-in themes (`Ivory`, `Alabaster`, `Mist`, `Sage`, `Blush`, `Obsidian`) with automatic system bar adaptation.
- **Preview Workbench**: Local interactive HTML preview under `preview/index.html`.

## Build

Requires JDK 21, Android SDK 35, and Gradle 8.9+:

```bash
gradle assembleDebug
```
