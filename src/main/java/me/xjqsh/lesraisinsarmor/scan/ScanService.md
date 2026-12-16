# ScanService

服务端权威的主动矿石扫描任务。

- 校验玩家资格、服务端有效扫描开关、扫描效果、冷却、耐久和维度；客户端不能指定结果。
- 来源选择统一使用 [ScanAbility](../equipment/ScanAbility.md).first：首个稳定键贡献获胜，HUD、请求和结算使用同一来源。
- 使用 `ScanVolume` 有界遍历；`NearestOres` 在整球遍历中保留最近的 256 个位置。
- 结果先在扣费前通过 [ScanOutput](ScanOutput.md) 准备（编码边界检查与待发包构造），准备失败直接失败且不扣耐久/冷却；耐久与冷却提交成功后才发送已准备结果，提交失败丢弃待发包并回滚耐久。
- 业务层不引用网络载荷、通道或发包器；请求、tick 与取消入口注入同一个 [ServerScanOutput](../network/ServerScanOutput.md) 适配器，测试使用记录输出。
- [ScanResult](ScanResult.md) 是只读领域结果，协议载荷 [ScanResultPayload](../network/ScanResultPayload.md) 引用领域上限并校验实际可编码性。
- 请求时保存载体物品的不可变 `ItemStack` 副本与物品 ID，并通过 [ScanJobParams](ScanJobParams.md) 保存原始扫描参数；结算前要求当前槽位仍是同物品且组件完全相同，并再次通过效果、参数、冷却和耐久校验。小数半径按原始 float 比较，只有遍历体积使用取整半径。
- 新协议在受理后发送 `started`；拒绝、取消、超时、维度/死亡/换装和状态写入失败都映射到有限领域原因，由网络适配器按含义换算。旧协议继续使用动作栏与原结果包。
- 请求与结算都检查 `ScanResultPayload` 基础通道；客户端无法接收结果时在收费前拒绝，绝不先扣耐久/写冷却再发现结果发不出去。
- 任务按玩家 UUID 保存；登出离线清理，在线死亡/维度变化/装备变化/数据重载发送取消。成功结果包是唯一成功终态。
- 只向请求玩家发送 `ScanResultPayload`；不写世界、不生成实体、不按 tick 发送进度。
