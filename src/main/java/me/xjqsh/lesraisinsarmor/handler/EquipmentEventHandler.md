# EquipmentEventHandler

装备刷新的事件适配器。只做事件转换，不包含玩法判断。

## 触发点

周期路径的性能分区见 [ModProfiler](../util/ModProfiler.md)。

- `EntityTickEvent.Post`：每 10 tick 调用一次 `EquipmentService.refresh`，正常 20 TPS 下最长约 0.5 秒延迟。
- 登录、重生、换维度、命令提交、数据包重载：主动调用同一个幂等入口。
- 登录时同时单播客户端展示用的服务端有效能力开关。
- 退出与 `Clone`：通过 [EquipmentLifecycle](EquipmentLifecycle.md) 清除旧实体的运行时状态；新实体在登录/重生事件重建。
- `OnDatapackSyncEvent` 且目标玩家为 `null`：服务端 `/reload` 后修复基础属性、刷新所有在线玩家并重新广播有效开关。
- `LivingEquipmentChangeEvent` 与死亡：复用 `EquipmentLifecycle.invalidateDerived` 轻量失效，不全量重算；本 Mod 自己提交的换装已在写入处同步失效并刷新，通知只是后续兜底。
- 服务端停止：清空弱引用缓存与问题记录。

## 明确不做

- 不在 `LivingEquipmentChangeEvent` 每次换装时全量重算；周期检查与显式入口足够。
- 不直接写属性、物品或效果状态。
