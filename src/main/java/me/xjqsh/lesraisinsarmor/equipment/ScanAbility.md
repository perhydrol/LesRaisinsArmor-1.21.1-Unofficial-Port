# ScanAbility

## 职责

扫描能力的唯一来源选择规则。输入按稳定键排序的 `EffectContribution`，输出首个 `ResolvedEffect.Scan` 及其 `EffectSource`。服务端 request/finish、`AbilityCache.derive`、客户端 HUD 都调用 `first`，不再从半径大小反推来源。

## 契约

- 顺序即优先级，与服务端历史行为一致。
- 选择结果同时保留来源与扫描参数；仅换装同款护甲时仍由后续组件快照校验决定请求是否有效。
- `hasDurability` 与服务端提交门槛一致：剩余耐久必须严格大于费用；创造模式与不可破坏物品豁免。
- 不读写组件、不解析装备、不拥有玩家状态。

## 变更记录

- 2026-12-13：统一原先 `ScanService.select` 的首个贡献语义与 `AbilityCache` 的最大半径语义。
