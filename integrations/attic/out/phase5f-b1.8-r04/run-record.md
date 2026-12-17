# phase5f-b1.8-r04 复验窗（5F-2r 双织点修复后首跑）

- 日期＝2026-12-17；jar＝creativeredo-agent.jar（commit 25b2152 后重建，25 json 在册）；
  靶＝b1.8（SHA1 3139E9C2…B410 对榫原始件）；timeout＝1800s。
- 织入面＝**三点全落**：`WROTE rv`（NEUTRAL 咽喉圈体＋neutralActive 旗标门）＋
  `WROTE tb`（NWRAP＝EntityMob 索敌宿主法 enter/deleg/exit，本批新织点首跑）＋
  `WROTE ul`（GATE 耐久，既有面零回归）。
- 异常面＝**零**：VerifyError／Exception in thread／TRANSFORM FAIL／SKIP 全 0 命中
  （game-stdout.log 全窗 grep 计数）。
- 生命周期＝跑满 1800s → harness timeout SIGTERM（exit code=null/signal=SIGTERM＝正常收窗，
  与 r03 同款）。
- 离线复验前置（同批在案）：DumpPlace b1.8 `rv`（@41 invokestatic neutralActive→@44 ifeq
  pass→IFNE→@112 iinc 落位）＋`tb`（@8 enter→@11 rv.a deleg→@14 exit）＋pre4 `wg` 抽查同形。
- **用户目验＝通过（口令「通过」2026-12-17）**：①创造态远离出生点连续移动无卡位复通
  （r03 位移冻结缺陷回归项＝根修确认）；②创造态怪不主动索敌（中立面维持）；
  ③生存态索敌/chunk 卸载零回归。5F-2r 缺陷批关账。
