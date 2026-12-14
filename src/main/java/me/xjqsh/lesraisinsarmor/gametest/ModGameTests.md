# ModGameTests

GameTest 注册入口。

## 职责

- 监听 `RegisterGameTestsEvent`，只注册本类，使 `@GameTestGenerator` 方法进入原版测试注册表。
- `HOLDERS` 列出所有测试类；`generateTests()` 交给 `ModTestFunction` 收集。

## 契约

- 新增测试类时必须加入 `HOLDERS`，否则测试不会运行。
- 测试只在测试环境生效：`runGameTestServer`、开发环境 IDE 运行，或显式 `-Dneoforge.enableGameTest=true`。生产环境不会注册。
- 不要在 `@GameTestGenerator` 里读取世界或客户端状态，它在启动期执行。

## 来源

Create 的 `CreateGameTests`（MIT）。
