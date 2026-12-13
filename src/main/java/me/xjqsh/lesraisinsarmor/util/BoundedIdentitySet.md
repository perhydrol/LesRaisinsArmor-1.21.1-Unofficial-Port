# BoundedIdentitySet

按对象身份去重的有界集合。

- 使用 `IdentityHashMap` 语义，不调用元素的 `equals/hashCode`；适合字段可变的短生命周期对象。
- 达到容量后整体清空并开始新 epoch，内存上限固定；淘汰后旧对象可再次被加入。
- `add` 返回当前 epoch 内是否首次加入；空元素直接拒绝。
- 只用于“同一实例不要重复处理”的局部保证，不承担持久去重或跨 epoch 语义。
