# PluginValidation

插件兼容性检查结果。

## 状态

- `OK`：可以安装并贡献效果。
- `NO_ARMOR_DEFINITION` / `SLOT_NOT_AVAILABLE`：护甲侧规则不满足。
- `NO_PLUGIN_DEFINITION` / `PLUGIN_INCOMPATIBLE`：物品或插件侧规则不满足。
- `NOT_ALLOWED_BY_ARMOR`：护甲白名单拒绝。
- `UNSUPPORTED_EFFECT` / `INVALID_EFFECT_PARAMS`：代码侧效果类型或参数无效。

## 语义

失败只暂停贡献或拒绝安装，不删除已安装物品。`display()` 提供带原因的命令输出。
