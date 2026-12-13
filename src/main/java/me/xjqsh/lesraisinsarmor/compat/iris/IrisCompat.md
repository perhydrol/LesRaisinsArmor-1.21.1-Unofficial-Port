# IrisCompat

Iris 的可选客户端桥。只在客户端使用，不进入服务端类加载路径。

## 公开契约

- `isAvailable()`：Iris 模组存在且 API v0 可解析时为 true。
- `isShaderPackInUse()`：当前有可用的世界渲染管线且不是原版管线。
- `isRenderingShadowPass()`：Iris 正在绘制阴影阶段。

## 类加载边界

- 本类不导入任何 `net.irisshaders.*` 类型，未安装 Iris 时加载本类不会触发 API 类解析。
- API 通过 `Class.forName`、`getInstance` 和两个公开方法反射调用；解析只执行一次。
- 仅在 `ModList` 报告 `iris` 存在后才尝试解析。解析失败记录一次警告并退化为 false。
- 反射调用失败返回 false，不向渲染循环抛异常。

## 时序与线程

- 只在客户端线程调用；没有缓存跨帧的游戏对象。
- 本类不接触 Iris 的 pipeline、shader、framebuffer 或配置文件。
- 扫描渲染只在 `AFTER_LEVEL` 调用，因此正常情况下阴影判断为 false；该判断是防御性约束，保证任何未来调用都不会把矿物扫描送入阴影阶段。
