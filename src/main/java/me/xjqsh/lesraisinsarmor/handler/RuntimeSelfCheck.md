# RuntimeSelfCheck

`/lrarmor selftest` 与 GameTest 共用的无副作用运行时自检入口。只依赖 `RegistryAccess`，不读取玩家、背包或世界状态。

## 契约

- `checkSerialization` 覆盖 `InstalledPlugins` 的 NBT 与网络往返、插件副本隔离、嵌套插件与条目上限拒绝、`EffectStates` 冷却往返，以及护甲 `ItemStack` 的组件持久化与网络往返。
- `withNetworkBuffer` 无论动作是否抛异常都释放分配的 `RegistryFriendlyByteBuf`。
- `checkArmorContent` 是独立的内容检查（`medical_chestplate` 的耐久 192、附魔价值 16、可损坏与护甲定义存在）。平衡调整会更新该检查；为兼容旧命令，`selftest` 的 `armor_stats` 字段和返回码仍包含它，但编解码回归用例只断言 `codecPassed` 的字段。
- `SerializationResult.codecPassed` 不含护甲数值；`passed` 才包含，命令用它与既有输出保持一致。

## 调用方

- [PluginCommandHandler](PluginCommandHandler.md) 的 `selftest` 命令，输出字段与历史版本一致。
- [PluginSerializationTests](../gametest/tests/PluginSerializationTests.md) 与 [ArmorContentTests](../gametest/tests/ArmorContentTests.md)。
- [RuntimeSelfCheckBufferTest](../../../../../../test/java/me/xjqsh/lesraisinsarmor/handler/RuntimeSelfCheckBufferTest.md) 覆盖异常释放路径。
