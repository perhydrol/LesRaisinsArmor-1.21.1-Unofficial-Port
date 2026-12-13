# ArmorRenderMode

GeckoLib 动画策略实验开关，启动时读取系统属性 `lrarmor.renderMode`。

| 值 | 行为 |
|---|---|
| `full`（默认） | 注册空闲控制器并完整执行父类动画处理 |
| `no_controller` | 不注册控制器，仍执行父类处理；仅用于定位控制器开销 |
| `static` | 保留控制器；当前动画文件确认无关键帧时短路父类 `handleAnimations`，否则完整回退 |

- 值只在类初始化时读取一次，切换后必须重启客户端，避免同一 `AnimatableManager` 混用两种策略。
- 不读取游戏配置，不修改全局 GeckoLib 类。
- 默认保持 `full`；没有实测证据前不把实验模式设为默认。
- 回退方法与测量口径见 [性能监控指南](../../../../../../../../doc/cookbook/performance-profiling.md)。
