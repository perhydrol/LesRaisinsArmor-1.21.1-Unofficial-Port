# RenderProfiler

独立客户端性能监控入口。默认关闭，不依赖服务端、装备业务或具体渲染器。

## spark 联动

默认不调用 spark。启用 `lrarmor.profile.spark` 后，仅在预热转入正式采集的首帧向本地客户端命令分发器请求一次定时采样。spark 超时必须大于 10 秒，更短会话只采集本模组数据。命令失败不阻断帧采集。spark 异步启动，时间窗口可能略有偏移，首帧包含命令分发开销。

命令没有返回可验证的会话标识。提前停止、取消或重载不会代替用户停止 spark，待原超时结束后再开下一轮。报告由 spark 本地保存，独立于帧报告。

## 关闭状态

- `isActive()` 只读一个静态字段。关闭时所有测点、帧回调、首次观察和状态查询都不读取 `System.nanoTime()`，不构造标签、不写集合、不写日志、不启动线程。
- 渲染代码可以无条件调用 `begin`/`end`；关闭时直接返回 0。

## 开启状态

- 会话状态由 [ProfileSession](ProfileSession.md) 持有，只在客户端线程读写。
- 帧边界来自 `RenderFrameEvent.Pre/Post`；开始、自动结束和手动结束都丢弃不完整帧。
- 资源重载或离开世界结束会话并记录终止原因，不把重载前后数据合并。没有有效帧时终止原因追加 `_no_frames`。
- 结束后由 [ProfileReporter](ProfileReporter.md) 在公共线程池一次性写出，客户端线程只接收完成回调。若写出完成回调在退出时序中丢失，60 秒后自动解除 `writing` 状态，避免永久阻止新会话。
- 详细测点每 16 次调用采样一次，采样位置按块轮换；计数值覆盖全部调用，耗时只包含实际样本。
- `profile_self_us` 记录监控自身的帧边界 bookkeeping 开销；关闭/开启的端到端差异仍需外部对照。

## 指标边界

- 所有耗时都是客户端线程单调时钟差，不是 GPU 时间。
- `armor_draw` 包含嵌套的 `animation`，两项不能相加。
- `visibility_resolve_*` 区分普通与 Epic Fight 路径；`visibility_apply` 与 `visibility_restore` 分别计时。
- `ef_prepare` 只是本模组 `PREPARE_MODEL_TO_RENDER` 回调自身耗时，不代表整个 Epic Fight 渲染。
- `first_seen` 只是首次观察时间，不能证明模型缓存命中或未命中。
- `scan_main_submissions`、`scan_shadow_skips`、`scan_surface_submissions`、`scan_outline_submissions` 按扫描 pass 计数；阴影跳过不会同时增加主画面或耗时统计。
- `equipment_view_rebuild_us` 只覆盖缓存重建；命中只计数不读时钟。`hud_layout_us` 只在布局键变化时采样，`hud_draw_us` 覆盖单层 HUD 绘制，`tooltip_static_us` 覆盖静态定义行，`viewer_catalog_build_us` 覆盖 JEI/EMI 目录构建。
- HUD 计数支持验收：无能力时 `hud_draws` 不增长；稳定布局时 `hud_layout_builds` 只增长一次；冷却整数秒变化才增加 `hud_text_updates`。
- 无样本指标输出 `null` 并标记 `available=false`。

使用说明见 [doc/cookbook/performance-profiling.md](../../../../../../../../doc/cookbook/performance-profiling.md)，设计依据见 [doc/rendering-plan.md](../../../../../../../../doc/rendering-plan.md)。
