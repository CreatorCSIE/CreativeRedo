# phase5i3-0129-r01→r03 — 5I-3 五法代靶 in-20100129-1452（勘正链全录）

- 日期＝2026-12-20；批＝5I-3；炸点链与修复面＝同 phase5i3-0128-r01（两靶同谱同制，
  r01 WHEEL 盲挂连坐／r02 ENTRY 宿主形不符／r03 phost＋wheelHost 全绿），本录只记 0129 差异面。

## r03 日志证据（game-stdout.log）
- MATCH in-20100129-1452（SHA1 03B858D3…对表）；transformer registered。
- WROTE d (3)＝INSTALL＋PLACE＋WHEEL；WROTE b/x (1)＝CSLOT；**WROTE g/a (2)＝ENTRY＋FLYTICK**；
  WROTE a/b/b (1)＝FLYMOVE；`Creative installed`＋`fly backport armed`；
  零 SKIP/VerifyError/Exception。
- 注：0128/0129 合成界面与创造盘同键位（I）＝原生冲突面在册，目验时留意切换语义。

## 验收状态
- 织入＋类加载＋形状门＝全绿（r03 日志在册）；盘面目验＝待用户晨验，窗重开命令＝
  `node integrations/attic/launch-smoke.cjs --version in-20100129-1452 --sha 03B858D31C090B629F406AA1D548AC7B25341F02 --timeout 900 --out out/phase5i3-0129-r04`。
- 三态＝原始（version-index Indev 表已存档行）。
