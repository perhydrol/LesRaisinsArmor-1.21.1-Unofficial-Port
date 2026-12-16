# Stillness

静止计时附件的不可变载荷。放在效果模型基础层，不依赖运行时规则、装备服务或注册初始化类；[ModAttachments](../init/ModAttachments.md) 只引用该类型，[VisibilityTracker](../runtime/VisibilityTracker.md) 负责读写和定锚。

- 字段保持附件原有存储语义：起始 tick、坐标、潜行/疾跑/着地/游泳/滑翔状态。
- `NONE` 是初始哨兵；`stillTicks` 遇到该哨兵或缺失状态返回 0。
- 修改字段或默认值需同步检查附件 ID 与客户端缓存清理。
