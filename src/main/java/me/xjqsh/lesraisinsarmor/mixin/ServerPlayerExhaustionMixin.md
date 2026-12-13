# ServerPlayerExhaustionMixin

重定向 `ServerPlayer.checkMovementStatistics` 内的 `causeFoodExhaustion` 调用。

- 仅移动造成的饥饿消耗经过 `ExhaustionRules.scale`。
- 不拦截食物、自然恢复或其他模组的消耗路径。
- 服务端专用语义，不引入客户端状态。
