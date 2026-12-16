# ScanFailure

扫描领域失败原因。只表达业务含义，不参与网络编码序号；[ServerScanOutput](../network/ServerScanOutput.md) 按含义显式映射到 `ScanFeedbackPayload.Reason`，未知值不会按 ordinal 猜测。`RESULT_UNAVAILABLE` 表示结果在扣费前无法构造可编码的待发包。
