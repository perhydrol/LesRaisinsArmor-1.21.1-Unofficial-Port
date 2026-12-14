# SmokeTests

GameTest 基建的金丝雀测试：结构能加载、模组内容已注册、mock 玩家可用。

## 用例

`platformLoadsAndModContentIsRegistered`

1. 断言测试结构 `lrarmor:gametest/smoke/platform` 已复制进测试维度。
2. 断言 `lrarmor:attacker_helmet` 注册为 `LrArmorItem` 且槽位是头盔。
3. 用 mock 玩家穿上该头盔并读回。

## 坐标约定

原版把结构方块放在模板西北角下方一格，所以 **相对 `y=1` 才是模板第一层**。`platform` 是 3×3×3 实心石头，断言 `(1,1,1)` 为石头。

## 边界

- 不测试任何玩法逻辑，只证明测试链路可用；玩法用例应新建测试类并加入 `ModGameTests.HOLDERS`。
- 结构文件是二进制，改动布局时同步更新这里的坐标注释。
