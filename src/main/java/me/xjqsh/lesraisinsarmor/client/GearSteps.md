# GearSteps

播放前按[客户端音量配置](../config/ClientConfig.md)缩放缓存的基础音量。零音量不消耗洗牌序列。

首次加入客户端单步播放。由[原版入口](../mixin/client/GearStepMixin.md)和[模组入口](../compat/presencefootsteps/mixin/PresenceFootstepsMixin.md)共用。每个穿戴者独立洗牌，同一游戏刻只播放一次，跨轮避免连续重复。弱键不保留已卸载实体。只使用本地声音通道，不发送网络事件。

资源清单见 [sounds.json](../../../../../resources/assets/lrarmor/sounds.json)。混音来自 Freesound 的 CC0 录音 [背包](https://freesound.org/s/657832/)、[尼龙](https://freesound.org/s/658410/)和[金属拟音](https://freesound.org/s/725400/)。
