# phase5j-inf-20100313-r01

- 日期：2026-12-20（5J 批族内抽查窗＝早代代表）
- 版本：inf-20100313｜SHA1 对榫｜原始件
- 锚：`java/agent/registry/fingerprints/inf-20100313.json`（group_Q 字母无关泛化产线，engine=true）
- 结果：**PASS**
  - `MATCH inf-20100313` → `Creative installed via net.minecraft.client.d (allocateInstance+manualFields)` → `fly backport armed`
  - WROTE 7 类：client/d×4（INSTALL+ENTRY+PLACE+WHEEL）＋client/g/a（FLYTICK）＋a/c/e/a（EP HURT）＋a/c/e（FLYFACTOR）＋a/b/k（GATE）＋client/a/d（TARGET）＋client/c/a/j（CSLOT）
  - `engine shell opened (items=43 maxOffset=0)`＋`engine container opened` ×3（用户实按开闭盘）
  - 零 VerifyError／零 SKIP／零 Exception
- 注：本靶＝早代 Indev 字母谱连续段（0227–0325 六靶同形），产线 v2 原判据即中；本窗验泛化后零回归。

---

**批终态勘正（2026-12-20 收口）**：本窗为 blockList 供源旧态记录；批终态＝blockScan 供源＋invMethods.changed（0330+ 代 IInventory 第 7 法）＋bedrockField 基岩门换发三件全落，复验见 phase5j-inf-20100420-r04／phase5j-inf-20100624-r03（items=191/171 全绿）。见 r04 run-record。
