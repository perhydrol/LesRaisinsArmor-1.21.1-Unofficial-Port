# ArmorModifierIds

属性修饰符稳定 ID 的生成规则。

## 规则

- 基础属性：`<item namespace>:<item path>/base/<attribute namespace>/<attribute path>`。
- 单件效果：`<item ns>:<item path>/innate/<effect key>/<attribute ns>/<attribute path>`。
- 套装效果：`<suit ns>:suit/<suit path>/<effect key>/<attribute ns>/<attribute path>`。
- 插件效果：`<armor item ns>:<armor item path>/plugin/<slot>/<effect key>/<attribute ns>/<attribute path>`。

## 保证

- 完整属性标识进入路径，同名不同命名空间的属性不会冲突。
- 同一效果的不同来源、不同插件槽不会共享 ID，拆除一个来源只删除自己的修饰符。
- ID 只依赖定义身份，不依赖运行顺序或哈希遍历。
