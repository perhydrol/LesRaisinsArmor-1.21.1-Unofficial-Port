# AbilityConfigPayload

## 职责

把服务端实际使用的三个能力开关单播给客户端，避免客户端本地 COMMON 配置与服务端不一致时误判能力资格。

## 契约

- 字段为 `enableArmorAttribute`、`enableArmorSetEffect`、`enableActiveScan` 的当前有效值。
- 可选客户端包；缺失时客户端只用于展示的降级路径仍读取本地 COMMON，服务端请求始终重新校验。
- 不包含玩家状态、装备、冷却或任何可写值。
- 登录、数据包同步与 COMMON 配置重载时由服务端发送。
