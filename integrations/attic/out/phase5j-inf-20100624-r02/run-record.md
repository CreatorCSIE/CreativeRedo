# phase5j-inf-20100624-r02

- 日期：2026-12-20（5J 批族内抽查窗＝晚代代表，PLACE 新形修复复验窗）
- 版本：inf-20100624｜SHA1 644C050E846035E06A6637BFFA2AFEE1E5769C8C｜原始件
- 锚：`java/agent/registry/fingerprints/inf-20100624.json`（callShape=onItemUseZ7 复产）
- 前情（r01 FAIL 案）：r01 窗 `VerifyError: net/minecraft/client/f a(I)V Inconsistent stack height 1 != 0`
  ＝0607+ 代 onItemUse 加显式 EntityPlayer 参（receiver Item＋stack/player/world＋IIII＝7 参），
  旧钩 (Object×3+IIII+String) 栈效差 1。r01 无 agent 对照窗正常起＝归因 agent 织入坐实。
- 修复：产线 group_F 新形标 `onItemUseZ7`（len(argt)==3∧ret=Z）＋AnchorTransformer.placeWrap
  Z7 钩 desc（Object×4+IIII+String）＋PlaceHooks.onItemUseNoConsumeZ7（guard 复用，stack=args[0]）。
- 结果：**PASS**
  - `MATCH inf-20100624` → `Creative installed via net.minecraft.client.c (reflectNewInstance+putfield)`
  - WROTE 7 类：client/f×4＋client/g/a＋a/c/e/a＋a/c/f＋client/a/e（TARGET）＋a/b/o（GATE）＋client/c/a/j（CSLOT）
  - 零 VerifyError／零 SKIP
- 同批复产：0607/0608/0611/0615/0616-1808/0617-1205/0617-1531/0618/0624/0625-0922/0625-1917/0627/0629
  十三靶 callShape→onItemUseZ7，其余键面零 diff；冒烟 70 靶全绿复跑在册。

---

**批终态勘正（2026-12-20 收口）**：本窗为 blockList 供源旧态记录；批终态＝blockScan 供源＋invMethods.changed（0330+ 代 IInventory 第 7 法）＋bedrockField 基岩门换发三件全落，复验见 phase5j-inf-20100420-r04／phase5j-inf-20100624-r03（items=191/171 全绿）。见 r04 run-record。
