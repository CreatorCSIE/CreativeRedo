# phase5h 三版对照窗（0110/0111/0122）— picker 引擎存量靶复跑关账

- 日期＝2026-12-20；批＝5H 续账（用户令「对剩下三版进行对照」）；jar＝本批构建（含 1231 blockCtor 修复）。
- 制式＝案卷 §3 等价对照：三锚开 `pickerRefs.engine:true` → 逐版实跑窗 → 引擎盘 vs 关账手盘
  同屏同交互逐项 diff（渲染＋功能双对齐）。

## 窗链与结论
- **in-20100110 r01**：install 绿＋`engine picker opened (RETARGET)` 多次，零 FAILED/VerifyError；
  窗正常关闭（exit 0）。用户目验＝**盘面通过**（面板/标题/hover/图标/落格/ESC 对齐手盘形）。
  另报差异＝「缺放置不消耗与飞行腿」——**非盘面回归**：0110 锚未登 flyRefs/placeRefs
  （5F-0c 补腿批范围＝5G 窗四靶，不含 0110；其 L1 notes 在册 canPlace 闸灭失＝时代形态）。
  用户裁定＝**记议题本批不补**（案卷议题池在册）。
- **in-20100111-2210 r01**：install 绿＋fly armed＋engine 路绿，窗正常关闭（exit 0）。
  目验＝**通过**（复用 0110 叶同 b/g 壳族，引擎盘一致）。
- **in-20100122 r01**：engine 路绿但窗被 900s 超时 SIGTERM 清掉（目验未完成）。
  **r02**（timeout 1800s）：install 绿＋`engine picker opened` 多次，目验＝**通过**。

## 结论
- **0110/0111/0122 三版 picker 引擎对照全过＝engine:true 转正**（四叶手盘全部吸收完毕，
  盘路数据化戒律闭环：picker 代新靶＝只产锚＋实跑）。
- 手盘 PickerScreen0110/0122/1231 保留＝对照组（案卷 §3）。
- 议题池＋1：0110 两腿（飞行回植钩面＋放置不消耗时代形）＝另批裁定方可产锚。
