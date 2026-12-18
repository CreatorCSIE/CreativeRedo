# phase5f-b1.9-pre4-r01 形制试跑窗（5F-2r 双织点跨代首靶）

- 日期＝2026-12-18；jar＝commit 58d604f 后件；靶＝b1.9-pre4-1434（SHA1 5C4831D9…932A 对榫）；timeout＝1800s。
- 织入面＝**三点全落**：`WROTE uv`（NEUTRAL 咽喉＝World.getClosestPlayer）、`WROTE wg`
  （NWRAP 宿主＝EntityMob.findPlayerToAttack）、`WROTE xt`（GATE 耐久）——跨代混淆名换形
  对榫（b1.8 rv/tb/ul 同构）＝形制成立首证。
- 异常面＝**零**：VerifyError／Exception in thread／TRANSFORM FAIL／SKIP 全 0 命中；跑满收窗。
- 离线复验（同批在案）：DumpPlace uv（@41 neutralActive→@44 ifeq→@55 ifne→@112 iinc 落位）＋
  wg（@8 enter→@11 uv.a deleg→@14 exit）体形全对。
- 用户目验（部分）：蜘蛛/洞穴蜘蛛索敌创造玩家＋苦力怕被击激怒——两项经真源对读裁定＝
  **忠实面非缺陷**（pre5 子类覆写本就无过滤；attackEntityFrom 反击仇恨无旗标路；
  案卷 §5「中立忠实面」条款，commit 8ba135f）。
- **余目验项（已由 r02 补验通过＝本靶关账 2026-12-18）**：①基类怪创造态不主动索敌 ✔；
  ②生存态索敌零回归 ✔；③创造无限耐久 ✔（见 [run-record r02](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase5f-b1.9-pre4-r02/run-record.md)）。
