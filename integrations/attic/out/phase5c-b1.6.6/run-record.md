# phase5c-b1.6.6 — 5C-1 飞行回植首窗（2026-12-15）

> 靶＝[b1.6.6.json](file:///e:/4k/github-projects/CreativeRedo/java/agent/registry/fingerprints/b1.6.6.json)
> 新增 `layers.flyRefs`（design-phase5 §3a 定版表：FLYTICK 三点＝da.o＋FLYMOVE 罩点＝lo.o @459；
> b1.8 真源＝EntityPlayerSP L144-165＋EntityPlayer L928-937）；FLYTICK/FLYMOVE 织入种首窗。

## 命令与件

- `node integrations/attic/launch-smoke.cjs --version b1.6.6 --sha F95FE05711D09553CA2A9089F981741C13D6B8C4 --timeout 240 --out out/phase5c-b1.6.6`
- gate：`staged jar OK (SHA1 match, reused)`（原始件对榫）。

## 日志验收面（全过）

| 项 | 证据 |
|---|---|
| 织入面 | `WROTE da (1 method(s))`（FLYTICK）＋`WROTE lo (1 method(s))`（FLYMOVE）首窗命中；余＝`Minecraft (3)`＋`gq`（HURT）＋`iw`（GATE）＋`pt`（TARGET）＋`nx`（PLACE）＋`mx/fh/rl`（INSTALL×3）＝5B 验收面不退化 |
| 影子面 | `fly backport armed b1.6.6`＝FlyHooks 五字段解析全中（ui.d/e、da.a、si.aQ/aX） |
| 安装 | `b1.6.6: Creative installed via rl (reflectDirect)` |
| 异常面 | 零 VerifyError／零 SKIP／零 `fly hook FAILED` |

## 目验结果（用户 2026-12-15）

双击起飞/降落/落地退飞＝过；**水平移动偏慢＝制式缺件否决**——本代空支 moveFlying 系数
硬码 0.02（b1.8＝jumpMovementFactor 飞行置 0.05），旧「无字段＝机动不增强」在册差不成立。
修复＝FLYFACTOR 织入种（r02 窗）。另：验收线「回生存禁飞坠落」经用户指正系编造（active 仅
install 置真，无回生存通道），spec §3 已勘正移除。

## 出窗

timeout SIGTERM（制式，非异常）。
