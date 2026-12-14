# phase4c-20100223 — 0223 切引擎回归（4C，2026-12-14）

> 靶＝[in-20100223.json](file:///e:/4k/github-projects/CreativeRedo/java/agent/registry/fingerprints/in-20100223.json)
> containerRefs 补 engine 键全表（字母独立钉，本窗 javap c/a/j＋c/a/g＋a/b＋a/b/k＋c/i＋c/k＋d 实物）；
> 同族窗＝[phase4c-20100130](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase4c-20100130/run-record.md)。

## 命令与件

- `node integrations/attic/launch-smoke.cjs --version in-20100223 --sha 801CE486BB7FD1B43A56BC5D226DFB1370C08678 --timeout 600 --out out/phase4c-20100223`
- gate：`staged jar OK (SHA1 match, reused)`＋`MATCH in-20100223`（原始件对榫）。

## 日志验收面（全过）

| 项 | 证据 |
|---|---|
| 织入面 | `WROTE net/minecraft/client/d (3)`＝INSTALL＋ENTRY,WHEEL；`WROTE net/minecraft/a/c/e`＝DMG（返 Z 代扩形）；`WROTE net/minecraft/a/b/k`＝GATE（wear 耐久抑制，容器代首登）；`WROTE net/minecraft/client/a/e`＝TARGET；`WROTE net/minecraft/client/c/a/j`＝CSLOT |
| 安装 | `Creative installed via net.minecraft.client.d (allocateInstance+manualFields)` |
| 引擎路 | `engine shell opened (items=43 maxOffset=0)`＋`engine container opened` **×2**——二开二闭＝壳类 CACHE 按 versionKey 记忆路（零重生成）活证 |
| 分页 | maxOffset=0＝单页禁滚（r02 勘正式；0223 l.a≈43 同 0130） |
| 异常面 | 零 VerifyError／零 `engine * FAILED`；`game exit code=0` |

## 代际形差在册（vs 0130，同引擎代码零分支）

- slotCanPlace＝`a:(Lnet/minecraft/a/b/k;)Z` 形参代（0130＝`a:()Z` 无参代）——锚表声明，生成器表驱动。
- fgHook＝`e_:()V`（0130＝`c:()V`）；drawScreen＝`a:(IIF)V`（0130＝`a(II)V`，本盘不覆写）。
- 绘制三面 owner＝c/k（0130＝b/m）；字体＝c/j.b（0130＝b/l.b）；纹理 tm＝d.m:a/k（0130＝a/i）。

## b1.7.3 接入面静态对照（design §5 行 4＝「引擎接入点＝当年手抄接入点」验证）

引擎键表（b1.6.6＝beta Container 代）vs b1.7.3 Cr* 手抄面（[b1.7.3.json](file:///e:/4k/github-projects/CreativeRedo/java/agent/registry/fingerprints/b1.7.3.json) L3 containerRefs＋[CrGuiCreative.java](file:///e:/4k/github-projects/CreativeRedo/java/agent/src/CrGuiCreative.java)／[CrContainerCreative.java](file:///e:/4k/github-projects/CreativeRedo/java/agent/src/CrContainerCreative.java)）逐项 diff：

| 引擎键（b1.6.6） | b1.7.3 Cr* 实物 | 判定 |
|---|---|---|
| guiFields.width/height＝ia.a/i | id.a/i（xSize/ySize 直链） | 同位 ✓ |
| guiFields.container＝ia.j:Ldu; | id.j（Container 引用） | 同位 ✓ |
| containerSlotsField＝du.e:List | dw.e（本窗勘误在册「槽表=dw.e 非 d」） | 同位 ✓ |
| containerAddMethod＝du.a:(Lgn;)V | dw.a(gp)V addSlot 全局号置 a | 同位 ✓ |
| containerClick＝du.a(IIZLgq;)Liw; | dw.a(IIZLgs)Liz;＝CrContainerCreative 覆写 doClick | 同形覆写 ✓ |
| carriedGet/Set＝iu.i()/b() | ix.i()/ix.b()＝Cr* 光标方法面 | 同形 ✓ |
| slotCtorDesc＝(Lls;III)V | gp(lw,d,x,y) | 同形 ✓ |
| invMethods 八法（ls 表） | lw 八法（a()/f_/a(II)/a(ILiz;)/c/d/y_/a_） | 同表 ✓ |
| texGetMethod＝jf.b(String)I | ji.b(String)I＝Cr* 纹理通道 | 同位 ✓ |
| guiDrawString＝se.b(String,III)V | sj.b＝Cr* 标题无阴影 | 同位 ✓ |
| guiTexRect/guiGradient＝tw.b/tw.a | tw.b/tw.a（Cr* drawRect/drawGradient） | 同位 ✓ |
| dragPoll 备选＝drawScreen（a(IIF)V 覆写轮询） | CrGuiCreative 覆写 id.a(IIF)V 拖拽轮询 | 制式 ✓ |
| screenField r:Lcy;/displayMethod a(Lcy;)V | da 谱同代 | 同代 ✓ |

结论＝引擎键表全部落位＝当年手抄接入点同构；跨代差异（字母/形参）皆由锚表声明消化，
Core/ShellFactory 零版本分支（AGENTS.md 锚表纪律达成）。

## 待用户目验面（交互等价）

同 0130 窗：取给四态／关屏回热键栏／背景切片与滑块绘制／滚轮单页 no-op。
