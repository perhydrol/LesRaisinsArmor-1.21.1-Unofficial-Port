# LesRaisinsArmor

- 模组入口只做基础装配：构造器接收 `IEventBus` 与 `ModContainer`，COMMON 配置通过容器注册。
- 三个 `DeferredRegister`（物品、效果、创造模式物品栏）统一注册到 mod 总线。
- 入口不引用客户端类型；客户端监听器由 `client` 包按 dist 自行注册。
- 迁移背景见 [doc/api-migration.md](../../../../../../doc/api-migration.md)。
