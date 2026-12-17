# ScanResult

服务端扫描结束后的只读领域结果：会话、维度、中心、持续时间和按最近优先（距离、x、y、z）排序且复制独立的坐标列表；构造器复制中心并强制执行该顺序。

- 数量上限 `MAX_POSITIONS` 与持续时间上限由本类声明，[ScanResultPayload](../network/ScanResultPayload.md) 引用并验证实际可编码性。
- 构造时复制每个 `BlockPos` 并改为不可变列表，后续世界变化不影响待发包。
- 不持有玩家、连接或物品引用；打包偏移由输出适配器完成。
