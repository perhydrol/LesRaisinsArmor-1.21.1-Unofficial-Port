# LivingEquipmentReader

把任意 `LivingEntity` 的四个类人护甲槽读成纯输入记录。

- 这是唯一直接读取装备 `ItemStack` 的装备入口；效果解析和伤害数学不接触 ItemStack。
- 支持原版玩家与通过实体类型标签加入的女仆，不依赖女仆渲染器或硬依赖。
- 输出 `RawArmor`（槽位、物品、插件、原生定义）供 `EquipmentResolver` 使用。
- 新增 `readSlots`，允许容器按装备槽提供物品，与实体读取共用空槽过滤和插件提取。
