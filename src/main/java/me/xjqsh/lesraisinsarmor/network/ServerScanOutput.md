# ServerScanOutput

服务端扫描的网络输出适配器，实现 [ScanOutput](../scan/ScanOutput.md)。每次请求、tick 或取消调用时包裹当前 `ServerPlayer`，任务对象不保存它。

- `canReceiveResult` / `canReceiveFeedback` 只检查连接通道；旧客户端动作栏由本类发送。
- `prepare` 把 [ScanResult](../scan/ScanResult.md) 的坐标打包为相对偏移并构造 `ScanResultPayload` 待发包；越界或非法参数返回 null，不发送也不改玩家状态。
- `succeeded` 只在领域提交耐久与冷却成功后发送已准备的结果；空结果且对端无反馈通道时补动作栏。
- 领域失败原因在 `toProtocol` 中按含义显式映射，不用枚举序号；旧客户端文案在 `oldClientKey` 保留原有区分。
