# run-record — 5F-0f 引擎窗 r01（in-20100124-2119，mod 件转正对象）

- jar＝`%APPDATA%\.attic\versions\in-20100124-2119.jar` SHA1=`3E2763615B4EFA0A35A5E03428FB4CD77A83672F`（gate 命中复用）
- agent＝out/creativeredo-agent.jar（5F-0f 制式：engine:true RETARGET 换道 ShellFactory＋ghostSlot
  影子光标后端＋slotSubclassable:false 原生槽旁门＋每格 SupplyCell crIdx 包装库存＋cursorInv=-1）
- 冒烟＝29 锚全 PASS（新增 rebuild ghostSlot 引擎靶全键面断言分支：guiContainer 无参 ctor／
  原生 Slot ctor／bg-fg 钩／a-i-j＋基座 c-d-b-g 字段／slotFields／IInventory 五法表／ItemStack
  双 ctor＋a-c／绘制三通道）

## 织入＋开屏证据（game-stdout.log）
- `WROTE net/minecraft/client/d (2)`／`g/a (1)`／`b/s (1)`（CSLOT 宿主＝COMPUTE_FRAMES 重帧，v52 件）／`c/c (1)`／`a/b/b (1)`
- `engine shell opened (items=43 maxOffset=0)` → `engine container opened (RETARGET)` 两次；
  **零 FAILED／零 VerifyError／零异常栈**（手盘叶未触＝引擎路直通，回落支未消费）

## 本批代码面（引擎吸收，AGENTS.md 盘路数据化戒律首兑现）
- `CreativeContainerCore`：ghostSlot 后端（影子 (id,count)＋ghostClick 全拦截三分＋syncGhost
  ghost Slot 喂基类 `l` 原生绘制路＋窗外 dropStack 落地）；`invGet/invGetDec` 按 crIdx 路由
  （含 invGetDec 旧直调 mStackCopy 在无包装代 NPE→漏共享母本的根修＝copyStack 复用）；
  滑块门控只对 ghostSlot 单页关（native 门恒开＝b1.6.6/0130/0223 零回归）；`allowUserInput` 键改可选
- `ShellFactory`：`slotSubclassable:false` 旁门（不产 Slot 壳；genInv 加 public crIdx 字段＋(I)V
  ctor 变体；limit 键表驱动裁剪）；open() ghostSlot 装配支（原生 b/j 直链 72＋9 槽＋cursorInv）
- `PickerHooks.doOpen`：RETARGET 路 engine:true 先行（玩家库存 rebuildRefs 三跳自取），
  失败/miss 回落 l2NewScreen 硬叶＝手盘 `PickerScreen0124` 转对照组
- 锚 `in-20100124-2119.json`：containerRefs 全键表转正（描述符全限定名＝indev 包名制，
  异于 b1.6.6 默认包短名）＋notes 5F-0f 条

## 目验结论（用户 2026-12-19）
- r01 引擎盘 vs 手盘 r16 同清单主体项过；**发现细节 bug＝「在 gui 内也可丢弃生成掉落物（需钉
  创造模式物品栏边界）」**——根因＝ghostClick 越界判形二次减面板偏移（x/y 入参已被 clickSink
  换成相对坐标，再撞绝对 left/top ⇒ 盘内恒误判窗外；手盘叶无此患＝其用原始绝对坐标判绝对界）。
  修复落 r02 窗关账（[out/phase5f0f-in-20100124-2119-r02](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase5f0f-in-20100124-2119-r02/run-record.md)）。
