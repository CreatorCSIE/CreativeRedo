# 5O 批目验 run-record（2026-12-22 抽查轮）

## 靶与窗
| 靶 | 窗 | 结论 |
|---|---|---|
| in-20100104-2258（**原始件**，本批唯一） | r01 L1 面过／E 键暴露 picker 未注入 → 判据扩形复产 → r02 **PASS 闭账** | r01＝装创/飞行/放置不消耗/免伤过；r02＝`CrPicker_in_20100104_2258` shell＋`engine picker opened (RETARGET)×2` 日志坐实，E 开自造选块屏／点击取给直写热键栏／回填全过（picker 代语义＝0.27~0124 段正解） |
| in-20100128-2200（高仿·Indev container 代） | r01 **PASS 闭账**（out/phase5o-0128-2200-r01） | E 开 container 盘／供给取给／下排三件（拿起/放置/异 id 交换同 id 合并）／滑轮分页／回填／飞行／放置不消耗全过；留痕＝列表 blockList 旧语义（＝Indev 代真源形制，原始 0128-2304/0130/0223 同谱，非缺陷） |
| inf-20100325-1545（高仿·Infdev） | r01 **PASS 闭账**（out/phase5o-0325-1545-r01） | 全项同构过；留痕＝blockList（＝本还原件供源实判，≠原始 Infdev blockScan，merge 制式勘正在册） |
| a1.0.8（高仿·Alpha，截图留证） | r01 **PASS 闭账**（out/phase5o-a108-r01） | 全项过（无 −999 槽区 quirk）；留痕＋截图＝盘内约 33 枚明显少于原始 blockScan 全 ID 面＝还原件 blockList 形制，非引擎缺陷 |

## 判据扩形链（2258 窗案，本批唯一代码改动）
1. **根因**＝`anchor_gen._pair_cands` 要求 K 有 `<init>(I)V`——早 0.31（≤0104）ItemStack 四 ctor＝
   (LB;)V/(LB;I)V/(II)V/(LK;I)V 无 (I)V＝strict 零候选整层 miss（入口三判据 base/display/retarget 全过）。
2. **修**＝放宽兜底支（strict 空才跑；命中＝`stackCtorDesc="(LB;)V"`＋`stackWriteMode="blockCtor"`＝
   PickerHooks 1231 先例路）；金门回归＝0110 全 40 键 PASS＋b1.6.6 gold_beta FAIL=0
   （strict 非空早退＝在册靶输出逐字节不变）；0130/0223/0420 diff＝draft⊃在册（手工缺键豁免噪声，非回归）。
3. **复产**＝2258/2154 rebuild 全形（pickerRefs 10＋rebuildRefs 23＋blockCtor）；0040 维持 L2 零产＝
   2009-12-23 早于库存更新无基座（真源如此）。两件冒烟 expect 6→7。

## 高仿供源旧语义留痕（三窗共性，议题池在册）
- inf/alpha 高仿窗用户两度留痕「方块列表旧语义（非扫 ID）」——锚面实判＝blockList（还原件
  注册表形状），验收语义＝「还原版特性对齐」＝PASS；原始代 blockScan 补全与否＝
  PROGRESS 议题池待裁题，本批未动。

## 门状态（终版）
- registry 191 锚（47 新靶 notes 全落窗结论）；build 绿（192 json 入 jar）；**SMOKE OK: all anchors**；
  金门 b1.6.6 FAIL=0＋0110 全 40 键 PASS（判据扩形后回归在册）。
- 窗日志＝integrations/attic/out/phase5o-{2258-r01,2258-r02,0128-2200-r01,0325-1545-r01,a108-r01}。
- 抽查轮＝四窗全 PASS（1 原始＋三代高仿各 1 代表窗）＝5O 批收口。
