# phase5i3-0129-r01→r05 — 5I-3 五法代靶 in-20100129-1452（勘正链全录）

- 日期＝2026-12-20；批＝5I-3；炸点链与修复面＝同 phase5i3-0128-r01（两靶同谱同制，
  r01 WHEEL 盲挂连坐／r02 ENTRY 宿主形不符／r03 phost＋wheelHost 全绿），本录只记 0129 差异面。

## r03 日志证据（game-stdout.log）
- MATCH in-20100129-1452（SHA1 03B858D3…对表）；transformer registered。
- WROTE d (3)＝INSTALL＋PLACE＋WHEEL；WROTE b/x (1)＝CSLOT；**WROTE g/a (2)＝ENTRY＋FLYTICK**；
  WROTE a/b/b (1)＝FLYMOVE；`Creative installed`＋`fly backport armed`；
  零 SKIP/VerifyError/Exception。
- 注：0128/0129 合成界面与创造盘同键位（I）＝原生冲突面在册，目验时留意切换语义。

## 验收状态（r03 时点——后被下节翻案，盘面实未开）
- 织入＋类加载＋形状门＝全绿（r03 日志在册）；盘面目验＝待用户晨验，窗重开命令＝
  `node integrations/attic/launch-smoke.cjs --version in-20100129-1452 --sha 03B858D31C090B629F406AA1D548AC7B25341F02 --timeout 900 --out out/phase5i3-0129-r04`。
- 三态＝原始（version-index Indev 表已存档行）。

## 晨验翻案（r04→r05＝fix-forward 批，真根因收口）
- 勘正链与修复面＝同 phase5i3-0128-r01 下节（两靶同谱同制：r03 phost 织入死码 g/a 假绿→
  真入口＝主类 d.f()V 与 0130 统一模型同形→egs 含 G 本体修生成器重产锚（wheelHost 键
  消失）→phost 面全删→r04 ShellFactory getDec NPE 表驱动裁剪→r05 全绿目验通过），
  本录只记 0129 差异面。
- r05 日志证据（game-stdout.log）：MATCH in-20100129-1452（SHA1 03B858D3…对表）；
  WROTE d (4)＝INSTALL＋ENTRY＋WHEEL＋PLACE；WROTE b/x (1)＝CSLOT；WROTE g/a (1)＝FLYTICK；
  WROTE a/b/b (1)＝FLYMOVE；`Creative installed`＋`fly backport armed`；
  零 SKIP/VerifyError/Exception；用户目验通过。
- 门复跑＝SMOKE OK 全 46 锚（expect 5）；金门 0130/0223 双 FAIL=0；13 已入库锚零变化。
