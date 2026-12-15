# phase5c-r02-b1.7.3 — 5C-1 机动勘正窗（FLYFACTOR，2026-12-15）

> 修复面同 r02-b1.6.6（ls.a_ 三点 moveFlying 同构换发 flyFactor；锚键补
> `moveMethod:"ls|a_|(FF)V"`/`factorCall:"a:(FFF)V"`）。

## 命令与件

- `node integrations/attic/launch-smoke.cjs --version b1.7.3 --sha 43DB9B498CB67058D2E12D394E6507722E71BB45 --timeout 240 --out out/phase5c-r02-b1.7.3`
- 离线复核＝DumpPlace b1.7.3 ls → `WROTE ls (2 method(s))`＋javap 三点插位全中（@21/@159/@376）。

## 日志验收面（全过）

| 项 | 证据 |
|---|---|
| 织入面 | `WROTE ls (2 method(s))`＋`WROTE dc (1 method(s))` |
| 影子面 | `fly backport armed b1.7.3` |
| 异常面 | 零 VerifyError／零 SKIP／零 `fly hook FAILED` |

## 目验结果（用户 2026-12-15＝通过）

双靶手感一致、水平机动跟手＝5C-1（beta 双靶飞行回植）全批通过。

## 出窗

timeout SIGTERM（制式，非异常）。
