# phase5b-b1.6.6 — 5B 放置不消耗首窗（2026-12-15）

> 靶＝[b1.6.6.json](file:///e:/4k/github-projects/CreativeRedo/java/agent/registry/fingerprints/b1.6.6.json)
> 新增 `layers.placeRefs`（design-phase5 §2 定版表：形 A＝useItem，宿主 `nx|a|(Lgq;Lfb;Liw;IIII)Z`
> 法尾 @45-59 换发 PlaceHooks 钩）；PLACE 织入种首窗。

## 命令与件

- `node integrations/attic/launch-smoke.cjs --version b1.6.6 --sha F95FE05711D09553CA2A9089F981741C13D6B8C4 --timeout 240 --out out/phase5b-b1.6.6`
- gate：`staged jar OK (SHA1 match, reused)`（原始件对榫）。

## 日志验收面（全过）

| 项 | 证据 |
|---|---|
| 织入面 | `WROTE nx (1 method(s))`＝**PLACE 首窗命中**；余＝`Minecraft (3)`（CLICK＋ENTRY,WHEEL 复合）＋`gq`（HURT）＋`iw`（GATE）＋`pt`（TARGET）＋`mx/fh/rl`（INSTALL×3）＝4C 验收面不退化 |
| 安装 | `b1.6.6: Creative installed via rl (reflectDirect)` |
| 引擎路 | `engine shell opened (items=197 maxOffset=16)`×3 |
| 异常面 | 零 VerifyError／零 SKIP／零 `place hook FAILED` |

## 排错在册（本窗两跑）

- r01＝**VerifyError(nx.a)**：placeWrap 钩 desc 误写 `III`（三 int），调用点实推 4 int
  （x/y/z/side）＝栈不符（旧校验器「Expecting to find object/array on stack」活证）。
  修复＝desc `IIII`＋重建；离线复现件（drafts/5b/DumpPlace）javap 核对织后 @45-61 形后 r02 全绿。
- 出窗＝timeout SIGTERM（制式，非异常）。

## 待用户目验面

创造态同堆连放 N 次 count/damage 不变；生存态放置照常耗堆（creativeActive 门）。
