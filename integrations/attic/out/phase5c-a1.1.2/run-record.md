# phase5c-a1.1.2 — 5C-2 Alpha 飞行回植窗（2026-12-15）

> 靶＝[a1.1.2.json](file:///e:/4k/github-projects/CreativeRedo/java/agent/registry/fingerprints/a1.1.2.json)
> 新增 `layers.flyRefs`（design-phase5 §3a：FLYTICK＝bi.j 三点＋FLYMOVE＝ge.j @348 罩 b:(FF)V＋
> FLYFACTOR＝ge.b 体内 a:(FFF)V 三点 @17/@148/@358）。**sneak 面在位**（lv.e:Z，gd 泵 @103 写点
> 实证）＝b1.8 全制式（±0.15D 双支），旧代唯一不缺件靶。可读源 EntityPlayerSP/MovementInput 双榫。

## 命令与件

- `node integrations/attic/launch-smoke.cjs --version a1.1.2 --sha F9B4B66F9C18BF4800D80F1C8865A837F92C6105 --timeout 240 --out out/phase5c-a1.1.2`
- gate：原始件对榫（SHA1 命中）。

## 日志验收面（全过）

| 项 | 证据 |
|---|---|
| 织入面 | `WROTE bi (2 method(s))`（FLYTICK＋ARM）＋`WROTE ge (2 method(s))`（FLYMOVE＋FLYFACTOR）；余＝`hq`（PLACE）＋`ev`（GATE）＝5B 面不退化 |
| 影子面 | `fly backport armed a1.1.2`＝lv.d/e、bi.a、kh.ao:D/aV:Z 解析全中 |
| 安装 | `Creative installed via jq (reflectNewInstance+putfield)`＋`gameMode c=100 armed`＋`playerController -> il` |
| 异常面 | 零 VerifyError／零 SKIP／零 `fly hook FAILED` |

## 离线织入复核（DumpPlace）

- bi.j()：flyPre@8（lv.a 前）／flyTick@44（sneak/ySize 支后、dm.j super 前）／flyPost@53。
- ge.j()：flyMovePre@352／flyMovePost@362；ge.b(FF)V：flyFactor 三点 @21/@159/@376。

## 目验结果（用户）

待目验（双击起飞／sneak−jump＋双支操控／落地退飞／水平机动／生存零回归）。

## 出窗

exit 0（harness 正常收窗，制式）。

## 目验（用户）

通过（用户活测 2026-12-15，口令确认 2026-12-16）：飞行制式全过＋生存零回归——收口见
design-phase5 §3c／§7（5C-2 闭环）。
