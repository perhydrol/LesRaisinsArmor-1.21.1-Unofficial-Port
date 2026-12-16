# ScanJobParams

扫描任务受理时保存的原始参数快照。半径保留 float，只有 `volumeRadius()` 按既有规则四舍五入后交给 [ScanVolume](ScanVolume.md)。

- `matches` 比较原始扫描效果，因此 12.5 变为 12.6 虽然取整后同为 13，仍判定为参数变化并取消结算。
- 半径 1 和 16 等边界沿用既有取整结果。
- 回归见 [ScanJobParamsTest](../../../../../../test/java/me/xjqsh/lesraisinsarmor/scan/ScanJobParamsTest.md)。
