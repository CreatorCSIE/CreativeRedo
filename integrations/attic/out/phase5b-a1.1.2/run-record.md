# phase5b-a1.1.2 — 5B 放置不消耗（2026-12-15）

- 命令：`node integrations/attic/launch-smoke.cjs --version a1.1.2 --sha F9B4B66F9C18BF4800D80F1C8865A837F92C6105 --timeout 240 --out out/phase5b-a1.1.2`
- 织入面：`WROTE hq (1 method(s))`＝**PLACE**（形 A：控制器 sendPlaceBlock 法尾 useItem 换发；il/ia 无覆写负活证）；零 VerifyError／零 SKIP／零 `place hook FAILED`。
- 安装：`Creative installed via jq (reflectNewInstance+putfield)`；出窗＝timeout SIGTERM（制式）。
- 待用户目验面：创造放置不耗＋动画在（返回值驱动制式）；生存零回归。
