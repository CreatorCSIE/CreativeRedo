# phase4-b166 实跑记录（通用容器引擎首靶，2026-12-14）

靶＝b1.6.6（原始件 SHA1 F95FE05711D09553CA2A9089F981741C13D6B8C4，F1/F2/F3 三榫在册）。
锚＝registry/fingerprints/b1.6.6.json（draft 40E/11W/0U 转正）；引擎＝CreativeContainerCore＋ShellFactory（design-container-engine §2，批准 2026-12-14）。

## 轮次

| 轮 | 结果 | 勘正 |
|---|---|---|
| r01 | ENTRY 换轨通（ContainerScreens.open 实证）；engine open 首败 NoSuchFieldException "a:I not in ia" | Core 名表未剥 `:desc` 壳→Anchor.fieldName 补全；engine 失败误回退编译盘路（生成壳 ctor 异形）→改直落 nativePicker |
| r02/r03 | 同因递修（tripleField norm／残留重复行） | owner\|name\|desc 三元面归一 norm() |
| r04 | 壳类定义通（Gui/Container/Slot）；Inv 壳缺 `<init>` NoSuchMethodError | genInv 补无参构造 |
| r04b | 校验器拒 doClick 生成体：locals{this,I,I,I,gq} | **du.a(IIZLgq;)＝四参面（slotId,button,shift,player）无 stateId**——装载序改 ILOAD1-3＋ALOAD4，Core.supplyClick 签名同步 |
| r05 | 织入面全绿（Minecraft×3＝ENTRY/WHEEL/CLICK、gq=HURT、iw=GATE、pt=TARGET、mx/rl=INSTALL）；会话未触开盘（自动驱动时序） | — |
| r06 | **引擎首靶全通**：`Creative installed via rl (reflectDirect)`＋`engine shell opened (items=197 maxOffset=16)`×3＋`engine container opened`；绘制/关屏/滚轮零异常、零 VerifyError、无崩溃 | maxOffset=ceil(197/8)-9=16 与勘正分页式吻合 |
| r07 | **用户实测勘正＝滚轮划不动滑块**。根因（本窗 -c 实证）：beta 屏在位时 runTick @282-293 先调 `cy.e()V`＝`while(Mouse.next())f()` 抽干 Mouse 队列，@363 吞轮读点（WHEEL steal 挂点）不可达——0130/0223 indev 无屏级泵故同制式可行。修复＝Gui 壳按 `mouseEventHook:"f:()V"` 覆写每事件鼠标法：dWheel≠0⇒Core.wheel 消费，＝0⇒透传 super；锚表＋案卷 §3 补键 | 织入面 WHEEL 保留（无屏时直透零影响） |
| r08 | 新壳过校验器、开盘 ×4 零异常（滚轮交互面待用户复测） | — |
| r09（用户实测） | **b1.6.6 滚轮行级跟手确认 ✓**。同报 b1.7.3 Cr* 盘＝一格换整页（b1.8 真语义应为一格剔一行）→ Cr* 分页面重写为勘正制式：`CrContainerCreative.pageCount(size/8-8+1)`→`maxOffset=ceil(size/8)-9`（≤0 单页禁滚）、`CrGuiCreative.f()` 滚轮支改 1/maxOffset＋单页 no-op＋每事件调试行（`b1.7.3 wheel=… maxOffset=… scroll=…`，复测核对用）、拖拽支补 maxOffset>0 守卫。b1.7.3 复测待用户。 | AGENTS.md 分页戒律在 Cr* 本体的收口（此前仅 0130/0223 编译盘改对，Cr* 留原式变体） |
| r10（用户实测） | **b1.7.3 滚轮行级通过 ✓**。用户裁定 a1.1.2/0630 同复该语义：CrGuiAlpha＋CrGuiNoContainer 四段改齐（pageCount 离散页→maxOffset 行级、fillPage 行偏移、滑块连续定位 145·scroll、滚轮 1/maxOffset＋单页 no-op、拖拽守卫）。0110 不涉＝其 L2 mode=rebuild 走 0.30 picker 路（B/I 键法整体换轨 openPicker，滚轮＝picker 列表原生行滚动，无 72 槽盘分页面）。b1.7.3 调试行保留待后续批次清。 | 分页勘正语义自此罩全五盘（0130/0223/b1.7.3/a1.1.2/0630）＋引擎（b1.6.6） |
| r11（用户实测） | **a1.1.2／1340／1835 三窗行级滚轮全通过 ✓**（out/phase4-wheel-{a112,1340,1835}：三窗皆 `Creative installed`＋`creative screen opened` 零异常；b1.7.3 r02 调试行实证一格＝1/17 等差步进、±120 增量按符号归一正常）。批末已清 CrGuiCreative.f() 临时调试行（每事件 println 系复测辅助件，收口删除）。 | 滚轮行级语义验收闭环＝六形态全过 |

## 在册未验面（下窗/后续批次）

- 视觉面人工确认（布局 72＋9 槽、b1.8 切片纹理、滑块位、标题）——r06 日志零绘制异常为必要条件非充分条件。
- 点击语义交互面（空光标 copy/同 id 增减/异 id 丢弃/shift 满堆）、滚轮分页消费、拖拽滑块——自动驱动覆盖有限。
- wear 免耐久实感、攻击解锁（TARGET 形已注）、SP 不误伤回归。
- 0130/0223 切引擎回归＋b1.7.3 接入面静态对照表（design-container-engine §5 后两行）。

## 冒烟

AnchorSmokeTest 11 锚全 PASS（b1.6.6＝8 注入点：INSTALL×3＋HURT＋CLICK＋GATE＋ENTRY＋TARGET）。
