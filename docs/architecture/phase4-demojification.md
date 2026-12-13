# Phase 4 去指纹案卷——路线 A 映射编译器＋路线 B 形状兜底

> 母本＝[创造模式考古案](file:///e:/4k/github-projects/minecraft-verification-analysis/minecraft-creative-mode-0.30-to-alpha-decay-analysis.md) §9.5（工具链选型与去指纹化：两路线混合裁定）＋§8 方法学（形状判据手工版）。
> 取证纪律移植＝姊妹仓 MCWorldAgent [AGENTS.md](file:///e:/4k/github-projects/MCWorldAgent/AGENTS.md) §2 戒律＋§3 源清单（用户钉：Phase 4 必须按该版本取证机制执行）。
> 现状基线＝[index.json](file:///e:/4k/github-projects/CreativeRedo/java/agent/registry/fingerprints/index.json) 九锚全实跑 A 级（Phase 1～2＋3 收口，2026-12-13）。

## 0. 问题定义

§9.5 裁定句：「不强制版本指纹」的正解不是抛弃指纹，而是**指纹数据化（A）＋无指纹兜底（B）**。

本仓 Phase 1～3 已完成第一层：代码侧零硬编码混淆名分支（GameModeSwitch 旧范式已数据化掉），运行时契约＝per-version 锚表 JSON。但**表的生产方式仍是逐版纯手工 javap 取证**——九锚每枚都是整窗人工审计。Phase 4 的对象是生产链，不是运行时：

- **路线 A**：tiny 映射语料→锚表编译器的半自动产表（机器候选＋人工终审），并把「读映射」这件事实体化为可回归的工具。
- **路线 B**：无映射/丢失版本的形状匹配兜底（案卷 §8 判据表自动化），最小闭环。

运行时面（Anchor.java／AnchorTransformer.java／锚表 JSON schema）**本批冻结不动**——A/B 全部落在离线工具与 registry 生产流程。

## 1. 版本取证机制（MCWorldAgent 戒律移植，逐条生效）

| # | 源戒律 | 本仓 Phase 4 落地条款 |
|---|---|---|
| F1 | 索引唯一权威（§2.1-1） | 版本存在性只认考古仓 [version-index.md](file:///e:/4k/github-projects/minecraft-verification-analysis/indexes/version-index.md)；tiny 语料目录名（`src-minecraft-0.31-20100130`）≠索引名（`in-20100130`），对应关系逐件登记进语料登记表，未登记件不入管线 |
| F2 | SHA1 对榫前置（§2.1-2） | 任何 jar/映射用作取证前先以 SHA1 对上索引行；对不上按不存在处理。编译器输入闸门＝`--jar --sha1` 双验 |
| F3 | 三态标注（§2.1-3） | 新锚 `indexState` 必填原始/高仿；高仿件只作线索与兜底演示，不作验收对象（承本仓 AGENTS.md 实跑纪律） |
| F4 | 逐版独立钉表，禁借表禁派生（§2.2-5） | 同谱家族（如 survivalWorld 闸族 0131～0223）tiny 相邻只作**候选加速**；编译产物仍逐成员槽 javap 终审，禁「同线近同」直接入表 |
| F5 | Source-Code First（§2.2-6） | tiny 命中≠事实：每槽必经结构断言（类存在/签名相符/指令形状）；javap 截断引用不得直接采信 |
| F6 | tiny 漂移重钉（§3 语料行） | 语料质量参差、逐件实测覆盖率；陈旧/漂移以实 jar javap 重钉（MCWorldAgent 先例 a1.0.16/a1.2.2；案卷 §9.5 边界 1 已点名三把刀＝1231 基类布尔字段消失／0630 扁平化／a1.2.0 类名顶替——创造控制器判别特征正是被逐构建改写的部分） |
| F7 | 机器生成分级（§2.2-10） | 编译输出逐槽分级 **Exact / Weak / Unresolved**；候选表（drafts）不得直接充当运行时指纹，仅人工确认者转正入 `registry/fingerprints/` |
| F8 | 静态结论必经活体复核（§2.2-7） | 路线 A 编译入表的新锚仍须实跑窗（launch-smoke harness）过验收才算收口 |
| F9 | G1/G2 边界禁外推（§2.2-8） | c0.30×2（可读名家族）不入 tiny 管线；形状匹配不得以「结构相似」跨家族外推（G1 判据与 G2 判据分表） |
| F10 | 金标准对账 | 现有九枚手写锚（全活体 A 级）＝编译器回归金标准：**reconcile 模式逐字段 diff=0** 方为工具验收（先例＝MCWorldAgent「B2 候选必须与人工金标准逐字段对账」） |

## 2. 路线 A——映射编译器（build-time，非运行时）

### 2.1 形态裁定

决策＝**离线编译器 `tools/anchor-compiler/`**（Python3＋javap 子进程＋tiny v2 解析），不在 agent 内挂运行时 tiny reader。理由：

1. 运行时契约已收口（Anchor 槽装载＋[AnchorSmokeTest](file:///e:/4k/github-projects/CreativeRedo/java/agent/tests/AnchorSmokeTest.java) 全按 JSON 表建），改契约＝全部活体面重做，违背最小改动。
2. tiny per-version 数百 KB 入 jar＝体积＋热路径新增解析面，agent 侧无收益——运行时只需「表是事实」，翻译发生在产表时。
3. 姊妹项目同型先例＝F1 编译器＋B5 转写器（drafts→对账→入表三段式），机器结果只产候选的纪律已在 MCWorldAgent 验证过。
4. F7 分级、F10 金标准、活体复核全部落离线侧才有挂点。

### 2.2 语料

- **主源**＝姊妹仓 [src-minecraft](file:///e:/4k/github-projects/minecraft-verification-analysis/src-minecraft) 各构建目录 `client.tiny`（tiny v2 两列 `official→named`，约 95 构建，Classic 0.0.12a～Beta 1.9-pre5）。本窗抽验（0130 件）：`c/c→PlayerControllerCreative`、`c/a→PlayerController`、`d.a→playerController`、`World.x→survivalWorld`、`Session.l.a→registeredBlocksList`——本仓锚槽 named 面对照齐整。
- **备源**＝RetroMCP/Ornithe 线上语料：缺件时取回，先按 F1/F2 对榫索引行再入登记表（MCWorldAgent 高仿实物源同款纪律）。
- **覆盖现状**（4A-0 corpus.json 定稿，99 件全结论：对榫 82／漂移 4／缺件 5／无本地 6／未登记 2）：1223/0110/0130/0630×2/b1.7.3 六锚三向对榫全中（锚表 jarSha1＝本地实算一致）；**a1.1.2 语料目录在（源码树）但 client.tiny 缺**＝天然路线 B 试验田；c0.30×2 属 G1 不入管线（F9）；漂移四件（0131-2244/0201×2/0202）＝tiny 独有 7 类在 jar 整包灭失（0202 案缺的正是 b/a＝GuiContainer 族包）⇒语料归属存疑，不入管线待重验（F6 活例——本仓 4A-2 候选因此钉死 0223＋b1.6.6，绕开漂移窗）。

### 2.3 slotSpec——槽声明面

锚表每槽声明为一条语义查询＋结构断言（声明表与九锚金标准反推对齐）：

```text
槽条目 = { jsonPath, namedAnchor(class|method|field), desc?, asserts[] }
asserts 例：
  classExists / noInit(构造器死活，creativeCtor=false 形)
  methodShape(指令形状模板：instanceof+IFNE 门／getfield×2+ifne+return 早退／
              NEW+DUP+ALOAD+GETFIELD×2+INVOKESPECIAL+INVOKEVIRTUAL 换屏指令对)
  fieldType(Z|I|L类) / fieldExists(沿超类链，冒烟已建同款)
  instanceofCount(全 jar 复扫钉门数，0130 锚 notes 形)
```

- 形状断言按时代分**共享模板＋逐版 override**，但终审逐版执行（F4）——模板只省打字，不省 javap。
- 断言面直接吸收九锚 notes 已成文的 javap 证据（如 0130 的 DMG 早退形、TARGET @530/@756 门形、CSLOT 体内 GETFIELD 光标字段验证）。

### 2.4 产物与对账

- `tools/anchor-compiler/drafts/<version>.md`＝候选表（逐槽分级＋javap 证据行），**本地对账面不入库**；转正件＝`registry/fingerprints/*.json`（`provenance` 记 `routeA-tiny:<语料行>`＋SHA1 对榫结果）。
- **reconcile 模式**：对九金标准逐字段 diff——G2 六锚（1223/0110/0130/0630×2/b1.7.3）期望 diff=0；a1.1.2 期望 Unresolved（语料缺件）；c0.30×2 期望跳过（G1）。任何非期望差异＝工具缺陷，先修工具再谈产表。

### 2.5 4A-1 对账收口记录（2026-12-13）

九锚全过三门：**G2 六锚 diff=0（unresolved=0）；a1.1.2 全 28 槽 Unresolved；c0.30×2 无 slotSpec＝skip（F9）**。附对账发现（4A-2 表清批次裁定面）：

1. **表缺件旗（0630×2）**：[inf-20100630-1340.json](file:///e:/4k/github-projects/CreativeRedo/java/agent/registry/fingerprints/inf-20100630-1340.json) `L3.controllerField "a:Lbb;"` 在 jar 无此字段——mc 具体类 r（=MinecraftAppletImpl，aw 唯一子类）链实测 aw.a:Z／r.a:MinecraftApplet／dd.a:Lgj;。[CreativeRedoHooks.armController](file:///e:/4k/github-projects/CreativeRedo/java/agent/src/com/creativeredo/agent/CreativeRedoHooks.java) 名面查 a 首中 r.a（final）→`f.set` 抛 IllegalAccessException（catch 只接 IAE）→外层 Throwable 静默记 FAILED——实跑 PASS 系 ENTRY 换轨承载，r11 换发是否真生效待活体日志复核。建议改钉 `b:Laj;`（aw.b＝playerController 正主，L1 已钉）或删槽。
2. **tiny 法行漂移两活例（F6 实证）**：0630 `EntityRenderer.updateCameraAndRender` tiny 钉 a(F)V，金标准 TARGET 宿主实为 d(F)V；b1.7.3 同锚 tiny 钉 b(F)V，实物 a(F)V——两枚均由「tiny 命中＋形状体核（instanceof bt/pj）」降级 Weak＋兜底改钉，值对榫。编译器已把体核挂进 method 面通用流程。
3. **rebuildRefs owner 约定成文**（[PickerHooks](file:///e:/4k/github-projects/CreativeRedo/java/agent/src/com/creativeredo/agent/PickerHooks.java) 消费面核正）：`iconsClass`＝静态实例持有类（0110/0130 a/c＝Tessellator，金标准名『icons』系历史误称——值同名异旗）；`iconDrawMethod` 宿主＝renderBlocksClass；`tmField` 宿主＝Minecraft。
4. **命名质量旗（值对榫、名存疑，人工终审记档）**：0630 `gi.X:B` tiny 名=unusedMiningCooldown（金标准语义＝原生 gameMode 创造字段）；b1.7.3 `ob.b:Z` tiny 名=field_1064_b（泛化）。
5. slotSpec 六文件落 `tools/anchor-compiler/slots/`（F4 逐版独立文件，0630 双枚不借表）；形状正则制式＝javap 注释斜杠内部名＋`\s+` 弹性列距＋MULTILINE。

## 3. 路线 B——形状匹配器（无映射/丢失版本兜底）

- **范围裁剪**＝L1 主面最小闭环：主类识别（G2＝`extends` 链＋runTick 形状＋控制器构造链 `new X→invokespecial→putfield f:L基类;`；G1＝`extends java.applet.Applet implements Runnable` 判据分表，F9）＋控制器旗标字段（`b:Z` 形）＋策略槽推导（构造器死活）。L2/L3 面留 Phase 4 后账（案卷 §9.5 边界 3 的两遍制跨类图遍历成本高，且创造盘判别特征恰是被逐构建改写的部分——纯形状在 1231/0630/a1.2.0 三刀处退化，不强攻）。
- **判据五层**＝案卷 §8 手工版自动化：JDK 类型／LWJGL 调用面／字符串常量（ProGuard 不洗 ldc）／内联 keycode（`bipush 48` 紧邻 isKeyDown）／指令形状。
- **输出**＝Weak 级候选 draft，仍走人工 javap 对账＋活体复核；命中≠事实（§9.5 边界 2）。
- **验收试验田**＝**a1.1.2 重推导**：该锚已有手写金标准（活体 A 级）且语料无 tiny——形状匹配器盲推导表与金标准 diff，已知答案下验工具真度；通过后再议一枚无映射高仿件演示（plan.md 验收条款，F3 口径＝线索非验收对象）。

## 4. 分批与验收门

| 批 | 内容 | 验收门 |
|---|---|---|
| 4A-0 | 语料登记表（tiny 件↔索引行↔本地 jar SHA1 三向对榫）＋编译器骨架（tiny v2 解析＋javap 断言器） | 登记表全件有结论（对榫/缺件/漂移）；骨架自测过 |
| 4A-1 | slotSpec 全槽面＋reconcile 模式 | G2 六锚 diff=0；a1.1.2=Unresolved；c0.30=skip；报告落 drafts |
| 4A-2 | 路线 A 产新锚 ×2（候选＝`in-20100223`＋`b1.6.6`，本地件＋tiny 双在，待 F1/F2 对榫定） | 编译→人工终审→入表→实跑窗 PASS（F8）；run-record 落 `integrations/attic/out/` |
| 4B | 形状匹配器 L1 最小闭环 | a1.1.2 重推导对账金标准（主面命中）；可选高仿演示件一跑 |

## 5. 红线与不做

- 不动运行时契约（Anchor/AnchorTransformer/schema 冻结）；不为产表便利给锚表加新槽语义——新槽必须先有金标准先例。
- 不做全 jar 反编译对照（案卷 §9.5 分工：映射解决命名，审计解决「哪个方法体该改成什么」——后者永远是人/实跑的面）。
- 高仿/无映射件不入正式支持表（除非 4B 演示件经完整 F8 活体链，届时单独裁定）。
- 不 push；提交纪律承前（Author=CreatorCSIE，-F msg 文件）。
