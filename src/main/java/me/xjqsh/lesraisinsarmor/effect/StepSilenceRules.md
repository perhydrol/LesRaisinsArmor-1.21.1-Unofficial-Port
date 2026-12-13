# StepSilenceRules

脚步静音判定，供客户端和服务端预测共用。

- 只对穿戴者、非冲刺、着地的普通行走/潜行生效。
- 潜行、暴露状态和游戏时间来自同步装备视图与 `EffectStateService`。
- 跳跃、落地、游泳、攻击、容器和方块交互保留原版声音与振动。
- 由两个 `Entity.vibrationAndSoundEffectsFromBlock` 包装注入调用。
