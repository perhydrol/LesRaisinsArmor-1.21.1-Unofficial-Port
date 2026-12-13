# ClientViewerRefresh

## 职责

给可选配方查看器适配器提供稳定的客户端事件桥：界面打开、配方更新和登录。查看器不再在运行时动态注册游戏事件监听器。

## 契约

- 始终作为客户端 `ScreenEvent.Opening`、`RecipesUpdatedEvent` 和 `ClientPlayerNetworkEvent.LoggingIn` 订阅者加载，不引用 JEI/EMI 类型。
- 三个动作默认是空操作；查看器运行时可用时安装，不可用时清除。
- 动作由查看器自行检查运行时、关卡、目录代次和是否已发布；桥接层不做缓存。
- 只在客户端加载，专用服务器不加载该类。
