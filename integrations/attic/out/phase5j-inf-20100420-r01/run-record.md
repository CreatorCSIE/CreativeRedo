# phase5j-inf-20100420-r01

- 日期：2026-12-20（5J 批族内抽查窗＝中代代表，字母漂移段首验）
- 版本：inf-20100420｜SHA1 27010A5137ABD2C8D8DF85E99C14F5406EC197B3｜原始件
- 锚：`java/agent/registry/fingerprints/inf-20100420.json`（group_Q 字母无关判据：G＝c/a/j（int 对 g/h）、click＝a(III)V 体引光标、draw＝a(IIF)V、主屏宽高 b/c、梯度＝iand 色分解支）
- 结果：**PASS**
  - `MATCH inf-20100420` → `Creative installed via net.minecraft.client.d (reflectNewInstance+putfield)` → `fly backport armed`
  - WROTE 7 类：client/d×4＋client/g/a＋a/c/e/a＋a/c/f（FLYFACTOR）＋a/b/k（GATE）＋client/a/e（TARGET）＋client/c/a/j（CSLOT）
  - 零 VerifyError／零 SKIP；正常退出（exit 0）
- 注：本靶验「就近 0630」裁定面——0420 实物＝多级包混淆（net/minecraft/client/c/a/j＝hj 同形），字母无关判据全链命中。

---

**批终态勘正（2026-12-20 收口）**：本窗为 blockList 供源旧态记录；批终态＝blockScan 供源＋invMethods.changed（0330+ 代 IInventory 第 7 法）＋bedrockField 基岩门换发三件全落，复验见 phase5j-inf-20100420-r04／phase5j-inf-20100624-r03（items=191/171 全绿）。见 r04 run-record。
