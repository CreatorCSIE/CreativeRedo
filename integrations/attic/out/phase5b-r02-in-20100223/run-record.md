# phase5b-r02-in-20100223 — 5B 勘正批重跑（2026-12-15）

> 修复＝clickSink 绝对→GUI 相对坐标换算（用户实测「拾石头得别的块＋异块直替不删」根因：
> 全体 miss⇒透传基类态机＝swap 语义泄漏；原生 Slot.isAtCursorPos 体内减
> (screenW-xSize)/2,(screenH-ySize)/2 本窗 javap 实证，引擎同制式补齐）。
> 放置动画 0223 无题（onItemUse 返 Z 驱动＝钩透传天然保留，本窗复核在册）。

## 命令

- `node integrations/attic/launch-smoke.cjs --version in-20100223 --sha 801CE486BB7FD1B43A56BC5D226DFB1370C08678 --timeout 240 --out out/phase5b-r02-in-20100223`

## 日志验收面（全过）

| 项 | 证据 |
|---|---|
| 织入面 | `WROTE net/minecraft/client/d (4 method(s))`（PLACE 形 C 离线核对：INVOKESTATIC `onItemUseNoConsumeZ(Object,Object,Object,IIII,String)Z`，drafts/5b/d0223_w.class javap 活证）＋`WROTE net/minecraft/client/c/a/j (1 method(s))`（CSLOT） |
| 安装 | `Creative installed via net.minecraft.client.d (allocateInstance+manualFields)` |
| 引擎路 | `engine shell opened (items=43 maxOffset=0)` |
| 异常面 | 零 VerifyError／零 SKIP／零 `place hook FAILED` |
| 冒烟 | 11 锚全 PASS（in-20100223＝6 点含 PLACE） |

## 待用户目验面

盘内点击石头槽 ⇒ 光标得石头；光标持 A 再点 B ⇒ 清空再拾（丢弃制）；放置不耗＋动画在；生存零回归。
出窗＝timeout SIGTERM（制式）。
