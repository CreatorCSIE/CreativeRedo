# phase5j-inf-20100420-r04 实跑记录（5J 收口窗：blockScan＋changed＋bedrockField 全量态）

- 版本＝inf-20100420（原始，jar SHA1 27010A5137ABD2C8D8DF85E99C14F5406EC197B3）
- agent＝本批终态 jar（71 指纹 json；blockScan 供源＋invMethods.changed＋bedrockField 三件全在）
- 窗＝launch-smoke 900s，正常退出

## 结果（用户目验 2026-12-20）
- **基岩可破＝PASS**：`bedrockField` 换发（clickMouse 体 `GETSTATIC B.<bedrock>` → `ACONST_NULL+NOP×2` 等长）后创造左键即碎。
- **物品吸取＝不缺**：用户裁定——引擎化批已验（0420 正常），本批不再列测项。
- 盘＝blockScan 全量（`engine shell opened (items=191 maxOffset=15)`＝62 块＋129 物品，注册表 ID 序时代忠实）。
- 零 AbstractMethodError／VerifyError／FAILED（r02 炸案的 `invMethods.changed` 修复在本窗延续有效）。

## 本窗连带勘案（入锚 notes 在册）
- 0420-r02 AbstractMethodError＝0330+ 代 IInventory 进化出第 7 法 `d()V`（0130 六法代无），产线补 `changed` 表驱动键修复；金门 0130/0223 零回归。
- 0420 无原生 gameMode（0630 `gi.X` 系后世面）＝基岩门走织入换发；生存侧 hardness<0 环路天然不可破＝零越权。
- 双草（id2/59）＋双布料（id61/62 同 `s` 类旗标对，62 带烟焰 randomTick）＝注册表遗留/内部槽＝版本事实；内部块过滤面留 5K 批（用户裁定「保留，等后面过滤」）。

## 门况汇总（5J 批终态）
- 产线 25 靶 FAIL=0（group_Q 字母无关＋supplyArray/itemClass/supplyItemArray/changed/bedrockField 全键面）。
- AnchorSmokeTest 70 靶 SMOKE OK；0130/0223 金门 FAIL=0（新键走 WL_GENERIC_EXTRA 豁免）。
- 抽查窗族：0313-r01／0420-r01→r04／0624-r02→r03／0627-r01 全绿。
