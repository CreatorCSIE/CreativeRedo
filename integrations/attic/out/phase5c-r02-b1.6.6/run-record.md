# phase5c-r02-b1.6.6 — 5C-1 机动勘正窗（FLYFACTOR，2026-12-15）

> 修复面＝r01 用户目验否决项「飞行水平偏慢」：lo.a_(FF)V 体内 INVOKEVIRTUAL a:(FFF)V
> （水 @21/岩浆 @159/陆 @376 三点，本窗 -c）换发 `FlyHooks.flyFactor`——飞行态⇒0.05F
> （b1.8 真源＝EntityPlayer L931 putfield bw=0.05f＋EntityLiving L551 空支取字段），
> 非飞行直通原值＝生存/怪物零回归。锚键补 `moveMethod`/`factorCall`；冒烟 12 点。

## 命令与件

- `node integrations/attic/launch-smoke.cjs --version b1.6.6 --sha F95FE05711D09553CA2A9089F981741C13D6B8C4 --timeout 240 --out out/phase5c-r02-b1.6.6`
- 离线复核＝DumpPlace b1.6.6 lo → `WROTE lo (2 method(s))`＋javap 三点插位全中。

## 日志验收面（全过）

| 项 | 证据 |
|---|---|
| 织入面 | `WROTE lo (2 method(s))`＝FLYMOVE＋FLYFACTOR 同宿主双种别复合在位；`WROTE da (1)`＝FLYTICK |
| 影子面 | `fly backport armed b1.6.6` |
| 异常面 | 零 VerifyError／零 SKIP／零 `fly hook FAILED` |

## 目验结果（用户 2026-12-15＝通过）

双击起飞/降落/落地退飞＋水平机动跟手（0.05 制）＝全过；生存零回归。5C-1 制式收口。

## 出窗

timeout SIGTERM（制式，非异常）。
