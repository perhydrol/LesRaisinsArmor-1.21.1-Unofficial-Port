# ScanJobParamsTest

覆盖 [ScanJobParams](../../../../../../main/java/me/xjqsh/lesraisinsarmor/scan/ScanJobParams.md) 的小数半径终检：12.5 通过效果解码、取整体积半径为 13 且原参数未变时判定匹配；12.6/12.4 虽取整相同仍判为变化；1 与 16 边界保持既有取整；持续时间、冷却或耐久费用变化同样使任务失效。
