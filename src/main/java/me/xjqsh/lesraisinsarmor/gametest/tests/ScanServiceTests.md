# ScanServiceTests

使用记录型 [ScanOutput](../../../../../../../main/java/me/xjqsh/lesraisinsarmor/scan/ScanOutput.md) 驱动 [ScanService](../../../../../../../main/java/me/xjqsh/lesraisinsarmor/scan/ScanService.md)，不需要真实连接通道；输出映射按玩家 UUID 隔离，清理只针对当前测试玩家，成功后再无条件推进 tick 检查不重复收费。

- 结果与反馈通道齐全时只受理一次、只发送一次成功结果、成功提交才扣耐久；限流窗口内重复请求静默。
- 请求时缺结果通道直接拒绝且不扣费。
- 结算时缺结果通道或结果无法准备时丢弃待发包且不扣耐久。
- 准备成功后写冷却失败时丢弃待发包、报告状态失败并恢复本次耐久修改。
- 在线取消使用已受理的正会话且不收费。
- 仅有结果通道的旧对端不收到反馈事件。

玩家为真实 `ServerPlayer`，测试结束从玩家列表移除并清理任务；真实握手和远端客户端仍属联机验收。
