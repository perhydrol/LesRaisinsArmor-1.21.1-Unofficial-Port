# EntityStepSoundMixin

对 `Entity.vibrationAndSoundEffectsFromBlock` 的两处声音/振动调用做包装。

- 通过 `StepSilenceRules.shouldSilence` 判断是否静音；只在普通地面行走/潜行时生效。
- 不取消方块交互、攻击、落地、游泳或跳跃声音。
- 客户端与服务端都使用同步装备视图，预测一致。
