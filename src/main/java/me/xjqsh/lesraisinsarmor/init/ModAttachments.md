# ModAttachments

非持久实体运行时附件的注册入口。

- `ABILITY_CACHE`：`AbilityCache.Entry`，能力缓存。
- `ATTRIBUTE_STATE`：动态属性已应用集合，供差量移除使用。
- `VISIBILITY_STATE`：[Stillness](../effect/Stillness.md) 静止计时载荷；注册层只引用这个基础类型，不引用运行时规则类。

附件以实体实例为键，客户端与内置服务端即使实体 ID 相同也不会串用；不序列化，重登、重生或换维度后从实物重建。模组构造器把 `REGISTER` 注册到 mod bus。
