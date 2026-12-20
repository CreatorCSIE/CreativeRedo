# phase5h-1231-r03 — 5H picker 引擎首靶（in-20091231-2255）关账

- 日期＝2026-12-20；批＝5H（design-picker-engine §2.2/§5 排产首靶）；jar＝creativeredo-agent.jar（本批构建）。
- 靶＝in-20091231-2255（sha1 3161652A6835C61817FDA6FE13245C57528ED418，indexState＝原始）。
- 双账＝①picker 引擎（PickerCore＋ShellFactory 薄壳＋doOpen pickerRefs.engine 换道，零新织入种别）
  ②1231 L1 类身份改造（flagField 灭失＝allocate 跳写旗）。

## 窗链
- **r01**：起窗后进程早退（exit -1，无异常栈，窗口层现象）；日志面 WROTE×4＋install 绿＋fly armed。
- **r02**：起窗全绿——`Creative installed via net.minecraft.client.e (allocateInstance+manualFields)`
  ＋`picker shell com.creativeredo.agent.CrPicker_in_20091231_2255`＋`engine picker opened (RETARGET)`
  多次，零 FAILED/VerifyError。用户目验报差异＝**点击取物非对应物品**。
- **r02→r03 勘正**（可读源 src-minecraft-0.31-20091231 双榫）：本代 `ItemStack(int)` 只写
  **iconIndex**（itemID=-1＝假物品）；官方 replaceSlot 真形＝`new ItemStack(Block.blocksList[id])`
  ＝制式代差（0110 代起 (I)V 才写 itemID）。修复＝rebuildRefs 加 `stackWriteMode:"blockCtor"`
  （(LBlock;)V 构造＝jar 实物 public ctor 在册），PickerHooks.doPick 分支；缺省路零回归。
  该 bug 系手盘/引擎共享面（1231 叶此前从未实跑＝首跑暴露），非引擎特有。
- **r03**：同日志面全绿＋用户目验「**通过**」＝点击图标＝对应方块入选中槽＋可放置；
  面板/标题/hover/图标/ESC 同屏同交互对齐关账手盘形。

## 验收面（案卷 §3 对照制）
- 渲染：面板黑→深蓝渐变／"Select block" 居中白字／hover 半透明白框＋1.6 倍／立方图标三面受光 ✓
- 功能：点击＝直写选中热键栏槽＋关屏／数字键换槽随原生 HUD／ESC 关屏 ✓（用户目验）
- 冒烟＝29 锚 SMOKE OK（含新 verifyPickerEngine＋blockCtor 断言）；
  金标准门＝0110/0111/0122/1231 四靶 anchor_gen pickerRefs 全键 FAIL=0（双路互证，drafts/5h/gold-*.md）。

## 结论
**in-20091231-2255＝picker 引擎首靶转正**（engine:true 在册）；0110/0111/0122 pickerRefs 键组
已登记未开 engine（对照窗另批复跑）。手盘 PickerScreen1231 保留＝对照组。
