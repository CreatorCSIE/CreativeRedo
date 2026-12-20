# phase5i — 5H-i 死叶清理回归窗（0110 picker 引擎 ∥ 0130 container 引擎）

- 日期＝2026-12-20；批＝5H-i（用户裁定 2026-12-20：「接下来可以考虑清理死叶类了，避免插桩找错」）。
- 背景＝AGENTS.md「死路清理另批裁定」条款激活。七靶（0110/0111/0122/1231/0124-1/0130/0223）
  已全 engine 转正＝编译盘/手盘叶成死重＋插桩找错坑源（0122 窗 VerifyError＝硬编 0110 叶炸点活证）。

## 清理动作
- 删死叶类 ×7：`src/PickerScreen0110`／`src/PickerScreen0130`／`src/CreativeContainer0130`／
  `src-5g/PickerScreen0122`／`src-5g/PickerScreen0124`／`src-5g/PickerScreen1231`／
  `src-0223/CreativeContainer0223`。
- 删隔离编译树＋孤儿 stub：`src-5g`／`stubs-5g`／`src-0223`／`stubs-0223`／`tools/Relocate0223.java`／
  `stubs/net/minecraft/{client/b,client/d.java,a}`（仅存活 `client/Minecraft.java`＝Cr* 默认包 stub 依赖）。
- build.ps1：摘 0223 段（L39-63）＋5g 段（L65-78）。
- 七锚 L2 摘 `newScreen` 键。
- PickerHooks：`doOpen`／`doOpenScreen`（container r7 支＋rebuild 支）三处加 `l2NewScreen==null` 守卫
  ＝引擎失败落保守不开屏（原生/SP 语义不误伤）。
- AnchorTransformer 零改动（织入纯按锚键，从不引用 agent 侧叶类＝本批核查确认）。
- 存活路叶保留：b1.7.3 系 `Cr*`（L3 移植面，非引擎靶，jar 内 14 类）＋b1.6.6 运行期薄壳
  （newScreen＝`CrShell_b1_6_6$Gui`＝生成壳非编译叶，锚键不动）。

## 验收
- build 绿；jar 内死叶类数＝**0**；Cr* 保留 14；AnchorSmokeTest **28 PASS ＋ SMOKE OK**（29 锚含 b1.6.6）。
- 回归窗（本批 jar）：
  - **in-20100110 r01**：MATCH＋install 绿＋`engine picker opened (RETARGET)`，零 no leaf/FAILED。
  - **in-20100130 r01**：MATCH＋install 绿＋`engine container opened`，零 no leaf/FAILED。
  - 用户目验「已按 I，盘正常」＝双引擎族（picker＋container）删叶后唯一活路无回归。

## 结论
死叶清理关账：picker/container 引擎＝各转正靶唯一路，编译盘/手盘叶＋隔离树＋孤儿 stub 全退场，
插桩找错坑源根除。
