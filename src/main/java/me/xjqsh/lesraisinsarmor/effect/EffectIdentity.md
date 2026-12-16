# EffectIdentity

效果语义标识的唯一定义，供查看器页面分组使用；不包含 EMI/JEI 或目录编码逻辑。

- 类型化编码从 `EffectTypes.resolve` 的 `ResolvedEffect` 读取目标与行为开关，数值平衡参数不参与；与历史原始参数编码一致时作为页面身份。
- 历史原始参数编码保留为兼容回退：非法定义、未知类型以及任何与旧编码不一致的输入（例如未限定命名空间的旧 ID）都继续使用旧标识，避免静默合并或拆分旧页面。
- 规范化规则覆盖属性运算、伤害标签 `#` 前缀、伤害分类大小写、效果列表去重与顺序。

回归见 [EffectIdentityTest](../../../../../../test/java/me/xjqsh/lesraisinsarmor/effect/EffectIdentityTest.md)。
