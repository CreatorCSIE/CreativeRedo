# phase5c-in-20100130 — 5C-2 Indev 飞行回植窗（endFix 制式首窗，2026-12-15）

> 靶＝[in-20100130.json](file:///e:/4k/github-projects/CreativeRedo/java/agent/registry/fingerprints/in-20100130.json)
> 新增 `layers.flyRefs`（design-phase5 §3a）。**代形**：无 moveEntityWithHeading 罩层——移动泵＝
> AILiving.a(World,EntityLiving)V（EntityLiving.e() @16 entityAI 委派），重力 motY·0.98−0.08 在
> moveEntity 之后＝FLYMOVE 罩点写回必被覆写 ⇒ `endFix:true`＝flyPost 尾写回 saved·0.6。
> FLYFACTOR 宿主＝AILiving.a 三点 @306/@438/@569，receiver＝aload_3（形参 entityLiving2，
> 非 this）＝`factorOwner`/`factorRecvSlot:3` 显式登。motY＝float 面（k:F，FlyHooks F/D 分派）。
> sneak 缺件在册（g/b 无该字段）。

## 命令与件

- `node integrations/attic/launch-smoke.cjs --version in-20100130 --sha C871E820D5356B88B3AD854789162F8B9227C80C --timeout 240 --out out/phase5c-in-20100130`
- gate：原始件对榫（SHA1 命中）。

## 日志验收面（全过）

| 项 | 证据 |
|---|---|
| 织入面 | `WROTE net/minecraft/client/g/a (1 method(s))`（FLYTICK）＋`WROTE net/minecraft/a/b/b (1 method(s))`（FLYFACTOR） |
| 影子面 | `fly backport armed in-20100130`＝sneak null＋F 面 motY 解析全中 |
| 安装 | `Creative installed via net.minecraft.client.d (allocateInstance+manualFields)` |
| 异常面 | 零 VerifyError／零 SKIP／零 `fly hook FAILED` |

## 离线织入复核（DumpPlace）

- g/a.e()：flyPre@7／flyTick@17／flyPost@26（update/super 两点制式）。
- a/b/b.a(WL)V：flyFactor 三点 @309/@447/@584，各前 aload_3＝receiver 槽实证。

## 目验结果（用户）

待目验（双击起飞／±jump 上升／落地退飞／水平机动／生存零回归；下降＝双击复按退飞，sneak 缺件在册）。

## 出窗

exit 0（harness 正常收窗，制式）。

## 目验（用户）

通过（用户活测 2026-12-15，口令确认 2026-12-16）：飞行制式全过＋生存零回归——收口见
design-phase5 §3c／§7（5C-2 闭环）。
