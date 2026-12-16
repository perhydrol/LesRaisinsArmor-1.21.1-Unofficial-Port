# PluginSerializationTests

在真实注册表与数据包已加载的 GameTest 服务端中运行 [RuntimeSelfCheck](../../../../../../../main/java/me/xjqsh/lesraisinsarmor/handler/RuntimeSelfCheck.md) 的编解码检查。只断言组件持久化、网络往返、复制隔离、状态组件往返、嵌套与上限拒绝，不包含护甲数值，数值回归由 [ArmorContentTests](ArmorContentTests.md) 单独承担。

不接触玩家、背包或真实存档；每个断言直接取自同一次同步调用返回的结果。
