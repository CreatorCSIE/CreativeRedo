# phase5c-in-20100223 — 5C-2 Indev 飞行回植窗（endFix 制式，2026-12-15）

> 靶＝[in-20100223.json](file:///e:/4k/github-projects/CreativeRedo/java/agent/registry/fingerprints/in-20100223.json)
> 新增 `layers.flyRefs`（design-phase5 §3a）。**代形**：移动泵已收回 EntityLiving.f()V（无 AILiving
> 层＝0130 形差）——三点 INVOKEVIRTUAL e:(FFF)V @271/@401/@530；重力/阻尼在 moveEntity 后＝
> 同走 `endFix:true` 尾写回制式。receiver＝aload_1（@202 aload_0/dup/astore_1＝this 别名）＝
> `factorRecvSlot:1`，owner 缺省＝moveMethod.owner。motY＝l:F float 面。sneak 缺件在册。

## 命令与件

- `node integrations/attic/launch-smoke.cjs --version in-20100223 --sha 801CE486BB7FD1B43A56BC5D226DFB1370C08678 --timeout 240 --out out/phase5c-in-20100223`
- gate：原始件对榫（SHA1 命中）。

## 日志验收面（全过）

| 项 | 证据 |
|---|---|
| 织入面 | `WROTE net/minecraft/client/g/a (1 method(s))`（FLYTICK）＋`WROTE net/minecraft/a/c/e (2 method(s))`（FLYFACTOR＋TARGET 同宿主） |
| 影子面 | `fly backport armed in-20100223`＝sneak null＋F 面 motY 解析全中 |
| 安装 | `Creative installed via net.minecraft.client.d (allocateInstance+manualFields)` |
| 异常面 | 零 VerifyError／零 SKIP／零 `fly hook FAILED` |

## 离线织入复核（DumpPlace）

- g/a.f()：flyPre@7／flyTick@17／flyPost@26。
- a/c/e.f()：flyFactor 三点 @275/@412/@548，各前 aload_1＝receiver 槽实证。

## 目验结果（用户）

待目验（验收面同 0130）。

## 出窗

exit 0（harness 正常收窗，制式）。

## 目验（用户）

通过（用户活测 2026-12-15，口令确认 2026-12-16）：飞行制式全过＋生存零回归——收口见
design-phase5 §3c／§7（5C-2 闭环）。
