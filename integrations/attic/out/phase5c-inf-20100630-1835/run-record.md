# phase5c-inf-20100630-1835 — 5C-2 Infdev 飞行回植窗（2026-12-15）

> 靶＝[inf-20100630-1835.json](file:///e:/4k/github-projects/CreativeRedo/java/agent/registry/fingerprints/inf-20100630-1835.json)
> flyRefs 与 -1340 全对榫（本窗 javap：dd.e()V 两点制式＋ka.e() 重力 @185-211 在 d:(FF)V @270 前＋
> ka.d 三点 @17/@148/@279＋jz 泵 @93 jump 无 sneak）。

## 命令与件

- `node integrations/attic/launch-smoke.cjs --version inf-20100630-1835 --sha 88C1931650B0E5BE349017E124A7785A745111E9 --timeout 240 --out out/phase5c-inf-20100630-1835`
- gate：原始件对榫（SHA1 命中）。

## 日志验收面（全过）

| 项 | 证据 |
|---|---|
| 织入面 | `WROTE dd (2 method(s))`＋`WROTE ka (2 method(s))`；余＝`aw (3)`＋`gi`＋`cb`＋`hw`＝5B 面不退化 |
| 影子面 | `fly backport armed inf-20100630-1835` |
| 安装 | `Creative installed via r (reflectNewInstance+putfield)`＋`playerController -> bt` |
| 异常面 | 零 VerifyError／零 SKIP／零 `fly hook FAILED` |

## 目验结果（用户）

待目验（同 -1340 验收面）。

## 出窗

exit 0（harness 正常收窗，制式）。

## 目验（用户）

通过（用户活测 2026-12-15，口令确认 2026-12-16）：飞行制式全过＋生存零回归——收口见
design-phase5 §3c／§7（5C-2 闭环）。
