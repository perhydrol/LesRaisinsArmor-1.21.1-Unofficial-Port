# OreColorService

运行时矿石颜色表所有者，负责缓存复用、后台聚类和原子发布。

## 流程

- 启动时加载 `run/lrarmor/cache/ore-colors-v1.json` 并预发布有效颜色。
- 客户端 tick 中发现 dirty 时重建：先从当前图集采样每个 `c:ores` 方块，比较模型/贴图/背景指纹；命中缓存直接复用。
- 未命中的样本复制成纯数组后交给后台线程聚类；客户端线程只做一次不可变 map 交换。
- 单次聚类异常只回退该方块并记 debug 日志；后台任务整体失败会重新置 dirty 并在 5 秒后重试，不会永久卡住 `rebuilding`。
- 资源重载递增 generation，旧任务结果被丢弃；写入失败不影响内存表并触发重试。
- shader pack 切换不调用本类的 dirty/rebuild；缓存失效只由实际贴图、模型、背景指纹变化或算法版本变化触发。

## 查询

`colorFor(BlockState)` 先查并发替换的 block map，再查数据包覆盖和回退色。渲染与扫描 tick 只做 map 查找。

## 边界

- 不持有 sprite、模型或关卡引用。
- 缓存只保存方块 ID、指纹和 ARGB。
- 古代残骸无背景时走 `NO_BACKGROUND`，不再因 null 背景列表崩溃。
