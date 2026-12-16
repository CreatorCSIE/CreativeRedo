# phase5f-b1.8-r03 — 5F 样窗三跑（2026-12-16，双修复复验窗）

- 命令：`node integrations/attic/launch-smoke.cjs --version b1.8 --sha 3139E9C29B2C74F59EA04DE760AC2AF5BC21B410 --timeout 240 --out out/phase5f-b1.8-r03`
- 修复面＝r01 GATE 空栈 VerifyError（IFEQ 后补 ALOAD）＋r02 NEUTRAL 落点冻结（IFNE 落
  GOTO 前紧邻 IINC 增量块）双件入 jar 后复跑。

## 日志面结果（全过）

- `WROTE rv (1 method(s))`＝NEUTRAL；`WROTE ul (1 method(s))`＝GATE；
  零 VerifyError／零 FAILED／零 SKIP／零 inert。
- 存活＝跑满 240s timeout SIGTERM 制式出窗（r02 异常退出码不复现）；stdout 至
  `[skin64] texman upgrade: /mob/zombie.png`＝世界实体纹理已载＝游戏全程可交互。
- 离线织入复验同窗在案（DumpPlace＋javap）：`@49 ifne 106`→`@106 iinc 12,1`→`@109 goto 11`
  ＝continue 落增量块；ul `@7 aload_2` 二次装载在位。

## 待用户目验面

- 中立：创造态怪不主动索敌（r02 冻结不复现＝本窗首要目验项）；生存态索敌零回归。
- 耐久：创造挖掘/受击工具耐久不降；生存照常耗。
- 原生盘在位不退化（agent 零触面）。
