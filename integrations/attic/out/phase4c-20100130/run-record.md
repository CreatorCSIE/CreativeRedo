# phase4c-20100130 — 0130 切引擎回归（4C，2026-12-14）

> 靶＝[in-20100130.json](file:///e:/4k/github-projects/CreativeRedo/java/agent/registry/fingerprints/in-20100130.json)
> containerRefs 补 engine 键全表（无包装代形态首靶，[design-container-engine.md](file:///e:/4k/github-projects/CreativeRedo/docs/architecture/design-container-engine.md) §5 回归矩阵）；
> 母本窗＝b1.6.6 r06（[run-record](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase4-b166-r06/run-record.md)）。

## 命令与件

- `node integrations/attic/launch-smoke.cjs --version in-20100130 --sha C871E820D5356B88B3AD854789162F8B9227C80C --timeout 600 --out out/phase4c-20100130`
- gate：`staged jar OK (SHA1 match, reused)`＋`MATCH in-20100130`（原始件对榫）。

## 日志验收面（全过）

| 项 | 证据 |
|---|---|
| 织入面 | `WROTE net/minecraft/client/d (3 method(s))`＝INSTALL＋ENTRY,WHEEL 复合；`WROTE net/minecraft/a/b/d`＝DMG；`WROTE net/minecraft/client/a/d`＝TARGET；`WROTE net/minecraft/client/b/a/h (1 method(s))`＝CSLOT 守卫（形状＝体内 GETFIELD l 命中） |
| 安装 | `Creative installed via net.minecraft.client.d (allocateInstance+manualFields)` |
| 引擎路 | `in-20100130: engine shell opened (items=43 maxOffset=0)`＋`engine container opened`——薄壳四型（Gui/Slot/Inv 三型，无包装代零 Container 壳）ASM 生成＋Unsafe.defineClass 挂载一次成功 |
| 供源 | items=43＝l.a 精选名单非空数（r8b 裁定制式）；43＜72＝单页 |
| 分页 | maxOffset=0（r02 勘正式 ceil(43/8)-9=-4→0）＝滚轮/拖拽 no-op（b1.8 语义，编译盘同值） |
| 异常面 | 零 VerifyError／零 `engine * FAILED`／零绘制异常；`game exit code=0` |

## 引擎改动点（本窗最小改，b1.6.6 路零回归）

- [CreativeContainerCore.java](file:///e:/4k/github-projects/CreativeRedo/java/agent/src/com/creativeredo/agent/CreativeContainerCore.java)：
  无包装代分路＝槽表宿主 GuiContainer（j:List raw add）／光标 carriedField 字段反射面（h.l private）／
  clickSink 实装（编译盘 creativeClick 同式：前 72 槽命中接管＋新栈入光标，热键栏/窗外透传）／
  supplyMode:blockList（l2SupplyList→new i(block,1)）／纹理 tmField/tmLoadMethod 通道／
  stackMax 缺面回落 64／copyStack＝stackCtorId 路／invSize 补法（genInv 引用缺体＝b1.6.6 未触活面）／
  newSlot 形参面按 ctor 首参自适配（(Lh;…)⇒喂 gui）。
- [ShellFactory.java](file:///e:/4k/github-projects/CreativeRedo/java/agent/src/com/creativeredo/agent/ShellFactory.java)：
  open 无包装路重排（先造 Gui 后铺槽，热键栏宿主＝arg1 玩家库存）；genGui crInv 字段 visit 序正
  （ASM 字段先于方法——b1.6.6 未触分支）；genInv changed/useable 表驱动裁剪（indev a/b 六法）。

## 待用户目验面（交互等价）

取给四态（空光标/同 id 增减/shift 满堆/异 id 丢弃）、关屏回热键栏、背景切片/滑块——
日志面不证视觉；如与编译盘（`--no-agent` 对照或历史 r01-r03 记录）有差请指认。
