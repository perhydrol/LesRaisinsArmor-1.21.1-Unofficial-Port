# ProfileReport

不可变报告快照与 `summary.json` / `frames.csv` 写出逻辑。

## 输出

- `summary.json`：格式版本、创建时间、模式、终止原因、请求/预热/有效时长、环境版本、渲染策略、帧统计、调用计数、详细指标、cold 首次观察、口径说明。
- 调用计数包含 `scan_main_submissions`、`scan_shadow_skips`、`scan_surface_submissions`、`scan_outline_submissions`，阴影跳过不并入主画面提交或提交耗时。
- 新增 HUD/目录计数：配装视图重建与命中、布局构建、文字更新、HUD 绘制、静态 Tooltip 构建、目录构建/记录/候选对/重复 ID。查询目录构建不读取玩家装备。
- 格式版本提升到 3；新增计数保持附加字段语义。
- `frames.csv`：相对时间、帧号、帧间隔、帧渲染时间、每帧普通/EF 可见性调用、护甲绘制调用、EF 回调调用、动画调用与跳过次数。
- cold 模式在 `frames.csv` 末尾追加 `# first_seen_*` 段，并在 `summary.json` 的 `first_seen` 数组重复同一信息。
- 无样本的分位数为 JSON `null`；不写绝对资源路径、玩家名或服务器地址。

## 失败处理

`writeTo` 不抛出 IOException，失败返回 false。调用方只提示一次并恢复可再次采集的状态。写出在公共线程池执行，报告只包含已复制的原始数值。

字段定义见 [RenderProfiler](RenderProfiler.md)。
