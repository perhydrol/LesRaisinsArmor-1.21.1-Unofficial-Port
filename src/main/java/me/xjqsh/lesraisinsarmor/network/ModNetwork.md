# ModNetwork

模组网络通道注册。

- 版本 1 optional 通道保留原有空扫描请求与成功结果编码。
- 新增可选客户端包：`ScanFeedbackPayload`（结构化回执）和 `AbilityConfigPayload`（服务端有效开关）。
- 扫描请求由服务端判定资格、冷却和耐久；结果只发给请求玩家，客户端再次校验。
- 请求入口注入 [ServerScanOutput](ServerScanOutput.md) 适配器；服务端任务只保存玩家 UUID 与业务快照，不长期持有连接或玩家。
- 登录、数据包同步和 COMMON 配置重载时单播有效开关；对端缺少通道时静默跳过。
- `ModConfigEvent.Loading` 记录上次开关；重载时只处理本模组的 COMMON 配置，先比较新旧 `AbilityConfigPayload`，相同则不发包也不失效；服务器尚未启动时也更新基线，避免下次进服后漏判。
- 属性或套装效果开关变化时走 [EquipmentLifecycle](../handler/EquipmentLifecycle.md).refreshAfterRuleChange（失效派生状态并按新规则刷新属性）；仅护甲属性开关变化时对穿戴者修复基础护甲属性，不执行完整数据包重载流程。主动扫描开关关闭时取消扫描任务。
- COMMON 配置重载先切回服务器线程，再比较、失效、广播或取消任务；配置事件线程不直接修改服务端任务集合。
- 不携带物品栈、任意方块数据或每 tick 状态。
