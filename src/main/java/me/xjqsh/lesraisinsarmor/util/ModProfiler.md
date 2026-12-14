# ModProfiler

为 Minecraft 原版 Profiler 提供固定名称的分区。调用方传入当前线程对应的 Profiler 和无捕获方法引用。组件同步执行一次，异常原样传播，退出前配对弹栈。组件不持有世界或实体，也不单独启动采样。

| 分区 | 范围 |
| --- | --- |
| `lrarmor.visibility` | 每 tick 的静止检查，包括由此触发的能力缓存查询和重建 |
| `lrarmor.equipment_refresh` | 错峰周期刷新，包括解析和属性同步，不含登录等显式刷新 |
| `lrarmor.scan_queue` | 服务端每 tick 推进扫描队列，包括空队列检查，不含请求受理 |

原版分区与 spark 的调用栈采样独立。分析 spark 报告时按业务方法定位。
