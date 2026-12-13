# SuitDefinition

`lrarmor:suit` 数据包注册表的值。注册键就是套装身份，定义只描述完成条件、状态承载部位与效果。

## 字段

- `required_parts`：缺省为四个类人部位；必须非空、无重复且不含 `BODY`。
- `carrier_slot`：套装冷却等状态的承载部位，缺省胸甲，且必须属于 `required_parts`。
- `effects`：最多 8 项，效果键在定义内唯一。

## 语义

- `isComplete(parts)` 只检查 `requiredParts`，因此两件套或三件套不需要伪造缺失部位。
- 效果只在完成时展开一次；`EffectResolver` 使用 `carrier_slot` 建立套装来源。
- 数据包可以按文件覆盖、删除和恢复条目；缺失定义时套装永不完成，但已穿装备仍可正常解析。
