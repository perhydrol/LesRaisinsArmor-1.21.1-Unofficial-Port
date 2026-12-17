# EffectIdentity

效果语义标识的唯一定义，供查看器页面分组使用；不包含 EMI/JEI 或目录编码逻辑。

- 正常有效定义直接使用类型化编码：从 `EffectTypes.resolve` 的 `ResolvedEffect` 读取目标与行为开关，数值平衡参数不参与。
- 显式兼容分支只处理已知历史冲突：未限定命名空间的资源 ID，以及旧编码曾包含但该效果类型不使用的通用参数；这些输入保留历史标识，避免静默合并或拆分旧页面。
- 非法定义与未知类型继续使用历史回退编码，保持原有错误报告和分组路径。
- 规范化规则覆盖属性运算、伤害标签 `#` 前缀、伤害分类大小写、效果列表去重与顺序。

回归见 [EffectIdentityTest](../../../../../../test/java/me/xjqsh/lesraisinsarmor/effect/EffectIdentityTest.md)。
