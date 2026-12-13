# ClientConfigurationResourcesMixin

## 职责

配置阶段同步数据包注册表时，提供 known-pack 本地资源的只读回退。

## 契约

- 只修改 `ClientConfigurationPacketListenerImpl.runWithResources` 中有 known-pack provider 的那次 `Function.apply` 调用，不改变无 known-pack 的 `ResourceProvider.EMPTY` 分支。
- 先查询服务端选择并打开的 known-pack provider；只有该 provider 返回空时才查询客户端已加载的资源管理器。
- 不关闭注册表同步，不替换服务端数据优先级，不缓存资源，不改写注册表内容。
- 发生回退时写一条 WARN，包含资源位置，便于判断是否仍是 NeoForge 开发环境 known-pack 路径问题。
- 仅客户端 mixin；专用服务器不加载该类。
