# phase5c-b1.7.3 — 5C-1 飞行回植首窗（2026-12-15）

> 靶＝[b1.7.3.json](file:///e:/4k/github-projects/CreativeRedo/java/agent/registry/fingerprints/b1.7.3.json)
> flyRefs＝dc/uo/ls/gs/sn 谱（与 b1.6.6 全同构逐偏移对榫，design-phase5 §3a 表）。

## 命令与件

- `node integrations/attic/launch-smoke.cjs --version b1.7.3 --sha 43DB9B498CB67058D2E12D394E6507722E71BB45 --timeout 240 --out out/phase5c-b1.7.3`
- gate：`staged jar OK (SHA1 match, reused)`（原始件对榫）。

## 日志验收面（全过）

| 项 | 证据 |
|---|---|
| 织入面 | `WROTE dc (1 method(s))`（FLYTICK）＋`WROTE ls (1 method(s))`（FLYMOVE）首窗命中；余 5B/L1 面不退化 |
| 影子面 | `fly backport armed b1.7.3`＝五字段解析全中 |
| 安装 | `b1.7.3: Creative installed via rq (reflectDirect)` |
| 异常面 | 零 VerifyError／零 SKIP／零 `fly hook FAILED` |

## 目验结果（用户 2026-12-15）

与 b1.6.6 同：翻转/退飞制式过；水平偏慢同因（b1.8 0.05 支缺件）→ r02 FLYFACTOR 修复。

## 出窗

timeout SIGTERM（制式，非异常）。
