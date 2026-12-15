# phase5b-r02-in-20100130 — 5B 勘正批重跑（2026-12-15）

> 修复两件（design-phase5 §2 勘正批）：①clickSink 绝对→GUI 相对坐标换算（盘拾取错块/
> 异块直替根因，0130 同伏）；②形 B 加 ALOAD 0（mc）透传＋placeRefs swing 三键——
> 创造放置耗堆时补触发 itemRenderer.equipAnimationSpeed 同链（用户实测「放置无手臂动画」案）。

## 命令

- `node integrations/attic/launch-smoke.cjs --version in-20100130 --sha C871E820D5356B88B3AD854789162F8B9227C80C --timeout 240 --out out/phase5b-r02-in-20100130`

## 日志验收面（全过）

| 项 | 证据 |
|---|---|
| 织入面 | `WROTE net/minecraft/client/d (4 method(s))`（含 PLACE 形 B 织后离线核对：@394 ALOAD 0＋LDC＋INVOKESTATIC `onItemUseNoConsumeV(Object,Object,Object,IIII,Object,String)V`，drafts/5b/d0130_w.class javap 活证） |
| 安装 | `Creative installed via net.minecraft.client.d (allocateInstance+manualFields)` |
| 引擎路 | `engine shell opened (items=43 maxOffset=0)`×N |
| 异常面 | 零 VerifyError／零 SKIP／零 `place hook FAILED`（`Failed to fetch skin:`＝网络噪声非缺陷） |
| 冒烟 | 11 锚全 PASS（in-20100130＝5 点含 PLACE） |

## 待用户目验面

- 盘内点击石头槽 ⇒ 光标得石头（不再错块）；光标持 A 再点 B ⇒ 光标清空（丢弃制），再点 B 拾起。
- 创造态放置 ⇒ 手臂动画在＋不耗堆；生存态放置照常耗＋动画在。
- 出窗＝timeout SIGTERM（制式）。
