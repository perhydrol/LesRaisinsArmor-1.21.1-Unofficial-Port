# LesRaisinsArmor

- 模组入口只做基础装配：构造器接收 `IEventBus` 与 `ModContainer`，COMMON 配置通过容器注册。
- 注册项包括基础护甲材质、数据组件、物品、效果和创造模式物品栏，统一挂到 mod 总线。
- 入口不引用客户端类型；客户端监听器由 `client` 包按 dist 自行注册。
- 护甲与插件的权威数据在 `lrarmor:armor` / `lrarmor:plugin` Data Map；单件状态在 `lrarmor:installed_plugins` 组件。
- 迁移背景见 [doc/api-migration.md](../../../../../../doc/api-migration.md)，网络迁移记录见
  [doc/network-plan.md](../../../../../../doc/network-plan.md)。
