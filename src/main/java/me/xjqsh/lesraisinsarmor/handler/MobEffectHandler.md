# MobEffectHandler

数据驱动的状态效果免疫。

- 只拒绝获胜装备定义中列出的效果 ID；不使用 HARMFUL 分类，避免误伤 Spore 的中性/有益效果。
- 已存在的效果不被移除；Spore 共生等正面效果仍可应用。
- 服务端、穿戴者限定；查询 `EquipmentService` 的获胜贡献。
