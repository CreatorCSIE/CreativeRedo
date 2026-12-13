# Phase 3C 实跑记录 — inf-20100630-1340

- jar：`C:\Users\GAME\AppData\Roaming\.attic\versions\inf-20100630-1340.jar`
  SHA1 `121FFF417950AD72005CA4D882CA6269E874547B`（锚表命中，三态＝官方件）
- agent：`java/agent/out/creativeredo-agent.jar`（verbose）
- spec：`specs/phase3-l3-container.md` v2（gen=no-container 支）＋取证设计 `Temp/cr3c/design-3c.md`

## 轮次勘误链

| 轮 | 现象 | 根因 | 修复 |
|---|---|---|---|
| r01 | 按 I 无反应，回落原生背包 | GUI ctor 期 `dc.b`（Minecraft 引用）未设——mc 系 `displayGuiScreen` 后 `a(aw,II)` 才回填，盘内 `this.b.n` 直读必 NPE | 渲染引擎改由 ContainerScreens 按锚 `renderEngineField` 反射注入（统一 3 参 ctor，承 3B container 支 fieldOf 先例） |
| — | 键位勘正 | 0630 代背包键＝**I**（时代语义），非 b1.7.3 的 E；ENTRY 改写命中正常 | 验收清单按 I 键口径 |
| r02 | 图标错位＋带光标可复写创造槽＋无标题 | ①上窗布局笔记（9×5=45 槽 x=9/y=17＋背包 y=121）与纹理真容不符——像素实测切片＝**8 列×9 行=72 创造槽（x=8+18c/y=18+18r）＋快捷栏 9（y=184），无背包区**；②design B6「置 copy」自创语义；③B4「不画文字」裁定 | ①两代盘按纹理重排（TMP 72、分页 72/页）；②暂改「带光标＝忽略」；③补标题（0630 ej 无撞名 typed 直画；a1.1.2 字体件 kd 撞名三雷→标题跳过，差异见下） |
| r03 | 滑块错位＋标题白色＋画了阴影 | 滑块自创 (152,18) 系；标题误用 fx.b＋0xFFFFFF | 照搬 b1.7.3 盘已验收口径：滑块 (154,17+145scroll)、拖拽区 (155,17,14,162)、色 4210752 |
| r04 | 阴影仍在＋滑块出现不存在的第三停靠位 | `ej.a(String,III)` 字节码开头 x+1/y+1＝阴影版（fx.b 系其双绘包装）；无阴影核心＝`ej.b`＝`a(…,false)`（b1.7.3 sj.b 同语义）。滑块连续行程与离散页数不匹配 | 标题改 `ej.b`；滑块按页数定点 `track=145*page/(pages-1)`（N 页只落 N 个刻度） |
| r05 | 「不复写」语义纠偏（用户裁定） | 不复写≠忽略——b1.7.3 母本 `CrContainerCreative.infiniteClick`（b1.8 func_35309_a 同谱）＝同 id 左+1/shift 满堆/右-1，不同 id＝光标删除 | 两代盘 creativeClick 改完全同形；删自创「shift 复制入背包」支（母本无此形） |
| r06 | 创造破不掉基岩（用户发现，Infdev 独有） | 首判 DIG（gs.a(gi)F 首插 return 1.0f）——r07 证伪 | （见 r07） |
| r07 | DIG 织入命中（WROTE gs）但仍破不了 | **gs.a(gi)F＝死代码**（全 jar 无调用点）。真挖掘＝`aw.a(I)V` 左键瞬破（时代无进度制），基岩门＝@190 `block==gs.z && dd.X<100 → return`——`gi.X:B`＝**Infdev 原生 gameMode 创造字段**（public byte，全 jar 唯一引用即此门） | 撤 DIG 种别；install 反射写 X=100（零织入方案 v1） |
| r08 | 仍破不了 | install 时机＝游戏启动（控制器构造），`mc.g` 玩家件要等进世界才创建——首写读 null 静默返回（日志无 armed/FAILED 即此形状） | 守护线程 2s×60 重试＋开屏补写 |
| r09 | 可破，但守护线程有超时窗（用户裁定换思路） | 120s 窗口外进世界/换世界玩家重建＝X 归 0 不再武装 | **ARM 织入种别**（第 8 种）：`dd|<init>|(Law;Lfe;Lgg;)V` 每个 RETURN 前插 `armPlayer(this, version)`——玩家重建自动再武装；形状验证＝体内 `super gi.<init>` 健在，不符整类作废；守护线程删除 |
| r10 | **PASS**：世界底岩层亦瞬破（b1.8 完整创造语义） | — | 日志：`WROTE dd (1)`＋`gameMode X=100 armed`×2＋零异常 |
| r11 | 1835 抽查发现**无法攻击实体**（换发 bt 后） | 可读树实证 `EntityRenderer.getMouseOver @111`＝`pointedEntity!=null && !(instanceof PCC) → 写 objectMouseOver`——Infdev test 模式原生不写实体目标＝b1.7.3 TARGET 缺陷完全同谱（@79 reach-32 门亦同形） | TARGET 状态机零改动复用（吃 `INSTANCEOF creativeClass+IFNE`）；三锚入表：1340/1835=`cb|d|(F)V`（1340 tiny 实证／1835 无 tiny＝jar 直验 instanceof bt@221/@463）、a1.1.2=`iq|a|(F)V`（tiny）；冒烟 expect 升 {0,1,0,2,7,7,8,8}＋gate-pair 断言全命中 |
| r11 | **PASS（收口）**：1340 回验换发＋TARGET——`WROTE cb (1)`＋`playerController -> bt`＋`gameMode X=100 armed`＋开盘正常，用户确认攻击/基岩/盘全过 | — | 1835 r03 同项先过（`WROTE cb`＋换发＋攻击修复用户确认）；a1.1.2 r06 过（ARM＋换发＋标题译文一致） |
| r11 | 1835 换发 FAILED `bt.<init>(r)` | legacyfix 把运行时 Minecraft 子类化（r/fm），`getConstructor(mc.getClass())` 按子类查必空——**1340 r10 未暴露＝当时换发代码尚不存在** | 锚表 `controllerCtorArg`（0630×2="aw"／a1.1.2="net/minecraft/client/Minecraft"）按声明型查 ctor；1835 r03 复跑 `playerController -> bt`＋`WROTE cb`＋攻击正常＝用户确认修复 |

## 织入点终态（r10 日志）

- `WROTE aw (2)`＝INSTALL（构造器尾）＋ENTRY（i()V 键分支换发 4 参 open）
- `WROTE dd (1)`＝ARM（玩家构造器 X=100 武装）
- `WROTE gi (1)`＝HURT（EP 免伤）
- `WROTE hw (1)`＝GATE（damageItem 耐久抑制，首用触发）

## 时代差异记录（勘正后）

1. **~~a1.1.2 基岩豁免＝遗留~~（r11 勘正）**：a1.1.2 **有**同款门——可读树 Minecraft.java@655 `block!=bedrock || thePlayer.unusedMiningCooldown>=100`，tiny 实证＝`dm.c:B`（EntityPlayer 父类字段，r10 只查 bi 漏查 dm 致误判）。已入表 `gameModeField:"c:B"`＋`playerCtor:"bi|<init>|(...)"`＝ARM 同款织入，r06 实跑 `gameMode c=100 armed` ✓ 基岩可破。
2. **标题（r10-r11 两轮勘误）**：a1.1.2 字体件 kd 撞名三雷→反射路（锚 `fontField:"g:Lkd;"`）。r10 首版反射直调核心 `a(String,IIIZ)` **绕过 l10n 翻译入口**（l10n FR 挂点＝draw=a/b 入口法）致标题文字与 b1.7.3 盘不一致（用户裁定「看本仓 b1.7.3 界面语义」）——改锚 `fontDrawMethod:"b:(Ljava/lang/String;III)V"`（字节码实证 `kd.b`＝`a(…,iconst_0)` 无阴影入口）后译文一致 ✓。0630 侧 `ej.b` typed 直画本就走入口 ✓。
3. **PlayerControllerCreative 残件接线（r11，用户裁定「两个都接，0110 先例」）**：retromcp tiny（`MCWorldAgent/tools/retromcp/pages/versions/*.zip` 内 client.tiny）实证映射——0630：PCC=`bt`/PC=`aj`/SP=`bb`，`aw.a:Lbb;`；a1.1.2：PCC=`il`/PC=`hq`/SP=`ia`，`Minecraft.b:Lhq;`。install 尾 `armController` 换发：0630 声明型=SP 反射 set 被拒→**Unsafe.putObject 旁路**（allocateInstance 同路先例）；a1.1.2 声明基类型普通 set。**r10 首跑坑**：`NoSuchMethodException: il.<init>(fm)`——legacyfix 把运行时 Minecraft 子类化（fm），`getConstructor(mc.getClass())` 按子类查必空→锚表 `controllerCtorArg` 按**声明型**查 ctor。换发后原生四门全开：免 leftClickCounter（攻击无冷却）／setCurrentItem(creative)／shouldDrawHUD=false（无准星＝Infdev/alpha 原生创造形态）／onRespawn 铺 9 块（Session.registeredBlocksList 28 项≥9 无越界，单人也初始化）。X/c 门保留＝双通道（门在 clickBlock 调用方 @562/@655，与控制器无关）。
4. 纹理口径：b1.8 `allitems.png (0,0)-(176,224)` 切片（3B 已验路）在 0630 代＝8×9=72 槽布局；「9×5=45」系 b1.8.1 后布局，前窗笔记作废已勘正。

## 行为验收（用户上手）

- 无限取出六式（infiniteClick 同形）：r05-r06 轮确认
- 分页（滚轮/拖滑块，72 槽/页，滑块按页定点）：r04 轮确认
- 图标对齐/标题无阴影深灰/滑块贴轨：r04 轮确认
- 基岩创造瞬破（含世界底）：r10 轮确认
- 关屏复位/箱子回归/耐久/生存对照/攻击回归：沿 3A/3B 已验路＋r10 会话抽查

## a1.1.2 轮次（phase3c-a112-r01..r06，收口＝r06 通过）

| 轮 | 现象/修复 |
|---|---|
| r01 | 盘一次开出 ✓；标题缺（当时按差异跳过） |
| r02-r03 | 标题反射路首版＝invoke 参数打包错（`wrong number of arguments`）→修 varargs；标题出但**文字不一致**（绕 l10n 入口） |
| r04 | 改 b 入口 4 参前起机失败＝**环境侧**：legacyfix 远端升 26.12-attic.9 而 harness dryRun 不下载资产→手动补 .9 jar＋.meta（sha256+size 同款格式） |
| r05 | 标题译文一致 ✓；`controller swap FAILED: il.<init>(fm)` 实锤子类化坑 |
| r06 | **PASS**：`WROTE bi`=ARM＋`gameMode c=100 armed`＋`playerController -> il`＋零异常 |

## 1835 抽查（phase3c-1835-r01）

- 同 1340 混淆名骨架（锚表同字段）；日志要点＝`WROTE aw (2)`/`WROTE dd (1)`/`gameMode X=100 armed`/`playerController -> bt`/`creative screen opened (CrGuiNoContainer)`。
