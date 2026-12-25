# Enco

一款面向 **OPPO Enco X3** 的极简原生 Android 耳机控制与聆听统计应用。

相比官方欢律，**Enco** 更关注日常打开时的视觉质感与交互顺手度：去掉多余的引导和说明文字，把高频操作收进更克制的布局里，并补上了长期记录佩戴时长与音量习惯的统计模块。界面视觉参考了 [这个 UI 设计方案](https://xhslink.com/o/4yWLZMIdK56)。

👉 **[前往 Releases 下载最新安装包](https://github.com/qilens/enco/releases/latest)**

## LIVE · 实时控制

主界面围绕去底耳机主图展开，顶部直接展示左右耳及充电盒电量，下方提供 **降噪 / 关闭 / 通透** 三段切换与上下文展开条（降噪四档调节、通透人声强化）。`360° 空间音频` 和 `设备双连` 采用向上弹出的气泡卡片，切换时不打断当前视图。

<p align="left">
  <img src="docs/screenshots/live.png" width="240" alt="LIVE 实时控制" />
</p>

## STATS · 聆听统计

基于 Android 音频播放回调与本地 Room 数据库实时记录真实使用情况，不依赖耳机固件上报：

- 支持 `Today / 7D / 30D / 1Y / All` 区间切换，汇总总时长、日均时长、单日峰值与平均音量
- 正在播放的会话会实时推进（`–NOW`），间隔 15 分钟内的碎片播放自动合并为完整片段
- 点击 `VOL` 卡片可拉起底部抽屉，按五个音量区间查看各档位占总聆听时间的比例

> 建议：为保证精准获取时长，可在多任务界面将 Enco 下拉锁定，并在「设置 → 应用管理 → Enco → 耗电管理」中选择「允许后台高耗电」。

<p align="left">
  <img src="docs/screenshots/stats.png" width="240" alt="STATS 聆听统计" />
  <img src="docs/screenshots/stats_vol.png" width="240" alt="VOL 音量分布" />
</p>

## STYLE · 声学调音

将 5 组丹拿大师调音（至臻原音、高清解析、纯享人声、澎湃低音、丹拿特调）可视化为频响曲线卡片，同时支持新建、编辑和删除自定义 6 段均衡器，通过蓝牙 RFCOMM 直接下发到耳机生效。

<p align="left">
  <img src="docs/screenshots/style.png" width="240" alt="STYLE 声学调音" />
</p>

## 主题与设置

内置 6 套配色主题（Ivory / Alabaster / Mist / Sage / Blush / Obsidian），底栏支持与页面 1:1 跟手滑动切换。

<p align="left">
  <img src="docs/screenshots/settings.png" width="240" alt="主题设置" />
</p>

## 构建

需要 JDK 21、Android SDK 35 与 Gradle 8.9+：

```bash
gradle assembleDebug
```

## 实测性能

基于 vivo X100s（OriginOS 7 / Android 17）Release 包实机测得：

- **安装包体积**：`2.18 MB`（R8 裁剪，含黑白双色 1024px 无损透明主图）
- **帧率与渲染**：11,396 帧统计中位耗时 `6 ms`（GPU `3 ms`），95% 帧 ≤ `9 ms`，掉帧率 `0.11%`
- **内存占用**：总 PSS `124 MB`（Java 堆 `10.5 MB`，Native 堆 `18.2 MB`，图形显存 `61.8 MB`）
- **CPU 与后台耗电**：静置 / 后台全线程 CPU `0.0%`；熄屏挂后台监听服务实测约 `0.19 mAh/h`（挂满 24 小时约 `4.5 mAh`）

---

> 请注意：本项目目前仍处于早期开发阶段（v1.0.7），尚不完善。测试基于 OriginOS 7（Android 17）。
