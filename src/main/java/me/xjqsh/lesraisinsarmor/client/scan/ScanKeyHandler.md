# ScanKeyHandler

扫描键位注册与边沿触发。

- `key.lrarmor.scan` 默认 V，分类 `key.categories.lrarmor`。
- 点击只发送空 `ScanRequestPayload`；是否可用、冷却和耐久由服务端判定。
- 每客户端 tick 驱动 [ScanClientState](ScanClientState.md) 的过期/装备检查；登出时清理。
- 不包含渲染或颜色逻辑。
