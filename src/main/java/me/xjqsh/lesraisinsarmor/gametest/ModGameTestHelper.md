# ModGameTestHelper

在 `GameTestHelper` 上补充本项目测试常用的断言：能力系统访问、方块实体类型检查、经过时间与数值范围。

## 职责

- 物品与流体统一走 NeoForge capability（`Capabilities.ItemHandler.BLOCK`、`Capabilities.FluidHandler.BLOCK`），因此原版箱子和模组容器都能测。
- `assertSecondsPassed` / `whenSecondsPassed` 基于 `getTick()`，用于时序断言。
- `getBlockEntity(type, pos)` 在类型不符时给出实际注册名，便于排查。

## 契约

- `of(original)` 复用框架 helper 的 `testInfo`；不要另外构造 `GameTestInfo`。
- 容器断言要求该方块暴露 ItemHandler capability，没有 capability 会直接 fail；这是有意的，避免“没有容器也算空”的假通过。
- 只允许在服务端测试使用；这里引用的类全部是 common 包，不要加入客户端类型。
- 目前没有封装玩家交互流程，需要时直接用原版的 `makeMockPlayer` / `useBlock`。

## 来源

Create 的 `CreateGameTestHelper`（MIT），删除了传动装置、仪表、隧道等 Create 专属断言。
