# phase5b-inf-20100630-1340 — 5B 放置不消耗（2026-12-15）

- 命令：`node integrations/attic/launch-smoke.cjs --version inf-20100630-1340 --sha 121FFF417950AD72005CA4D882CA6269E874547B --timeout 240 --out out/phase5b-inf-20100630-1340`
- 织入面：`WROTE aw (3 method(s))`＝ENTRY,WHEEL＋**PLACE**（形 A：clickMouse @308 useItem 换发，本窗 placeRefs 定版）；余 4C 面不退化。
- 安装：`Creative installed via r (reflectNewInstance+putfield)`；零 VerifyError／零 SKIP／零 `place hook FAILED`。
- 出窗＝timeout SIGTERM（制式）。
- 待用户目验面：创造放置不耗＋动画在（本代动画由 useItem 返回值驱动＝钩透传天然保留）；生存零回归。
