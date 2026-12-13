# SuitDataProvider

生成内置 `lrarmor:suit` 注册表条目。

## 输出

- `data/lrarmor/lrarmor/suit/attacker.json`
- `scout.json`、`defender.json`、`medical.json`

## 迁移内容

- `attacker`：护甲韧性 +15、击退抗性 +0.25。
- `scout`：移动速度 +0.025。
- `defender`：移动速度 -0.02、伤害减免 15%。
- `medical`：生命低于 30% 时触发救援，冷却 600 tick，再生 100 tick、等级 3。

## 边界

- 运行时只读取注册表，不读取本类。
- 数据包可覆盖生成文件；新增套装只需新增 JSON，不需要改解析器。
- 生成器不写空字段；`required_parts` 与 `carrier_slot` 使用定义默认值。
