# SuitDataProvider

生成内置 `lrarmor:suit` 注册表条目。狙击者暴露条件和 DEA 两档抗性由套装数据配置，详见[套装说明](../../../../../../../README-cn.md)。

## 输出

- `data/lrarmor/lrarmor/suit/*.json`，共 17 份规则，覆盖 16 个外观系列和混搭规则。
- 每份规则包含必需部位、载体、效果、可接受外观、优先级和互斥组。

## 子弹专项

- 单件的 15%/30%/10%/5% 份额由 [ArmorDataProvider](ArmorDataProvider.md) 写入护甲数据。
- 完整奖励使用 `BulletAllocation.fullRatio`：普通系列取目标剩余的 40% 权重；愚者混搭按实际头胸腿脚单件值反推；愚者作战两件不发完整奖励。
- 运行时仍按乘法合并所有子弹减伤，生成阶段不根据玩家装备反向补足。

## 边界

- 运行时只读取注册表，不读取本类。
- 数据包可覆盖生成文件；新增套装只需新增 JSON，不需要改解析器。
- 生成器不写空字段；`required_parts` 与 `carrier_slot` 使用定义默认值。
