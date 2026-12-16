# ScanRequestTrackerTest

覆盖 [ScanRequestTracker](../../../../../../main/java/me/xjqsh/lesraisinsarmor/client/scan/ScanRequestTracker.md) 的会话水位、重复 `started`、迟到结果、旧协议单次结果和无重发/立即重发下的清理行为。

`lateStartedAfterClearingAnUnnumberedRequestCanAttachToAnImmediateResend` 记录当前协议限制：未获服务端编号的请求被清理后立即重发时，旧 `started` 无法与两次点击关联。修复需要新增请求标识，属于协议兼容性评审范围。
