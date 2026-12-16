# phase5c-inf-20100630-1340 — 5C-2 Infdev 飞行回植窗（2026-12-15）

> 靶＝[inf-20100630-1340.json](file:///e:/4k/github-projects/CreativeRedo/java/agent/registry/fingerprints/inf-20100630-1340.json)
> 新增 `layers.flyRefs`（design-phase5 §3a：FLYTICK 三点＝dd.e ＋ FLYMOVE 罩点＝ka.e @270 ＋
> FLYFACTOR＝ka.d 体内 a:(FFF)V 三点 @17/@148/@279；b1.8 真源＝EntityPlayerSP L144-165＋
> EntityPlayer L928-937）。sneak 缺件在册＝本代无潜行输入面（jz 泵五点无 sneak 支）。

## 命令与件

- `node integrations/attic/launch-smoke.cjs --version inf-20100630-1340 --sha 121FFF417950AD72005CA4D882CA6269E874547B --timeout 240 --out out/phase5c-inf-20100630-1340`
- gate：原始件对榫（SHA1 命中）。

## 日志验收面（全过）

| 项 | 证据 |
|---|---|
| 织入面 | `WROTE dd (2 method(s))`（FLYTICK＋ARM）＋`WROTE ka (2 method(s))`（FLYMOVE＋FLYFACTOR）首窗命中；余＝`aw (3)`（INSTALL×2＋PLACE）＋`gi`（HURT）＋`cb`（TARGET）＋`hw`（GATE）＝5B 验收面不退化 |
| 影子面 | `fly backport armed inf-20100630-1340`＝FlyHooks 解析全中（gj.d jump、sneak null 面、eq.n:D/u:Z） |
| 安装 | `Creative installed via r (reflectNewInstance+putfield)`＋`playerController -> bt`＋`gameMode X=100 armed` |
| 异常面 | 零 VerifyError／零 SKIP／零 `fly hook FAILED` |

## 离线织入复核（build 后 DumpPlace）

- dd.e()：flyPre@8（gj.a 前）／flyTick@18（gi.e 前）／flyPost@27（后）＝b1.8 三点定位。
- ka.e()：flyMovePre@274／flyMovePost@284（d:(FF)V @270 前后罩）；ka.d(FF)V：flyFactor 三点 @21/@159/@297。

## 目验结果（用户）

待目验（双击起飞／±jump 上升／落地退飞／水平机动／生存零回归；下降通道＝双击复按退飞，sneak 缺件在册）。

## 出窗

timeout SIGTERM（制式，非异常）。

## 目验（用户）

通过（用户活测 2026-12-15，口令确认 2026-12-16）：飞行制式全过＋生存零回归——收口见
design-phase5 §3c／§7（5C-2 闭环）。
