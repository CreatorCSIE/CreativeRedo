# CreativeRedo - Classic～1.0.0 创造形态 javaagent (Legacy Minecraft Creative Restoration Agent)

> 用 javaagent 在运行时把 **创造模式的供给语义**恢复/看齐到 Minecraft Java 版 Classic～1.0.0 全时线：
> ≤b1.7.3 段＝回植面（特权层＋落格式供给全时线可达，容器式供给自 Indev 20100124-2 起可行，0131 起协议更整）；
> b1.8～1.0.0 段＝**只做特性回扩**（盘/飞行/免伤原生在位零回植；后代创造特性选择性前移——如 12w17a
> 无限耐久、b1.9-pre5 中立→更早靶——每项单独真源在册＋裁定，不做整体看齐）。覆盖范围 2026-12-15 起由 Beta 1.7.3 扩至 1.0.0。
> 全部取证锚点来自姊妹仓 `minecraft-verification-analysis` 的
> [创造模式考古案](file:///e:/4k/github-projects/minecraft-verification-analysis/minecraft-creative-mode-0.30-to-alpha-decay-analysis.md)
> （§1.6 不可恢复裁定、§1.7 供给形态双谱系、§9 agent 三层上限、§9.5 工具链与去指纹化）。
>
> **语义权威分层（用户裁定 2026-12-15 改判）**：项目本质＝**b1.8 创造形态（盘 GUI＋免伤＋飞行＋瞬破）
> 向无此形态旧版的回植**＋逐项在册的后代增量——创造盘对 b1.6.6 前本就是新特性，故边界不是「复古纯度」
> 而是「**每一处语义可溯源，禁自创**」。在册增量：创造无限耐久＝12w17a（1.3.1 系）语义（b1.8 原生
> 照常耗耐久，旧名义已勘正）；怪物对创造中立＝b1.9-pre5（未做，可选）；1.3.1 形态分页盘＝未来 Addon 意向
> （取证源在册：`minecraft-release-bug-analysis` 仓 1.3.1.jar＋反编译索引三表，串扫定位已通）。

---

## 🌟 核心能力特性

### 已可用（Phase 0 骨架）

- 仓库骨架＋agent 构建链（JDK8 `javac`+`jar`，ASM 9.7 自动抓取＋SHA1 校验，`Premain-Class` 清单）——架构承自姊妹项目 MCWorldAgent。

### 规划中（见 plan.md 路线图，能力上限判决=案卷 §9.2）

- **L1 特权层（全时线）**：0.30 直接构造原类（§1.5）；0.31～0414 `Unsafe.allocateInstance`＋手写字段（§6.1）；1231 缺布尔字段用影子状态；0110+ 类体 retransform 修正（B 键目标／`shouldDrawHUD`——该闸只管红心/气泡，热键栏不受影响，案卷 §6.2 勘误；伪创造转真，§6.2）；Alpha 反射构造＋`putfield`；b1.x 反射直通。
- **L2 落格式供给·picker 谱系（全时线）**：0.30 复用原 `e/d`＋`d/a`；0.31+ 新写等价物（基类随时代换 `Screen`/`b/g`/`GuiScreen`；名单源 `creativeTiles`→`Session.allowedBlocks`→自遍历 `Block.blocksList`）。
- **L3 容器式供给·GuiContainer 谱系（0124-2 起）**：0124-2 原生五件套（`Slot`/`GuiChest` 双 IInventory 桥/点击选中换位丢弃状态机，案卷 §1.7 出生区间 (0122, 20100124-2119]）——"创造面板＝虚拟箱子＋玩家背包"；0131+ 起移植 b1.8 语义增量（shift 收集／分页签／无限堆）。
- **看齐补丁面**：0131+ 耐久抑制（单点 `ItemStack.damageItem(I)V`，§9.2——2026-12-15 名义改判＝12w17a/1.3.1 系增量，非 b1.8 原生）；免伤/掉落按 §3.5／§1.6 闸门对表。
- **Phase 5 规划（第一优先级）**：**飞行回植**（b1.8 真源已钉：`PlayerCapabilities` 四旗标＋`EntityPlayerSP` 双击跳，语料普查仅 b1.8 家族在位＝对全靶为机制回植；旧「不做飞行注入」红线作废——与盘回植初衷自相矛盾）＋**放置不消耗**（b1.8 实物待形核）。
- **明确不做**：b1.8 饥饿面（老时代空真）；虚空伤害旁路（b1.8 真语义在册，登记差异不实现）。

### 血统

- **取证底稿**：[创造模式考古案](file:///e:/4k/github-projects/minecraft-verification-analysis/minecraft-creative-mode-0.30-to-alpha-decay-analysis.md)（§2～§5 逐构建审计＝本项目 per-version 锚表母本，§9.3）。
- **架构样板**：[MCWorldAgent](file:///e:/4k/github-projects/MCWorldAgent)（premain＋锚表＋织入器＋无 Maven 构建链，同维护者同方法论）。
- **历史先例**：Betacraft `GameModeSwitch`（8 条硬编码分支＝本项目要数据化掉的旧范式，案卷 §6.1）；daxnitro Nitrous/Javassist 离线字节码补丁（[GLSL Shaders mod 案](file:///e:/4k/github-projects/minecraft-verification-analysis/minecraft-beta15-shaders-mod-analysis.md)）。

---

## 🧭 开发状态

| 阶段 | 内容 | 状态 |
|---|---|---|
| Phase 0 | 骨架＋构建链＋premain 冒烟 | ✅ 实跑通过（2026-12-12，[证据](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase0-smoke/run-record.md)） |
| Phase 1 | L1 特权层 × 锚表示例版（0.30 / 1223 / 0110 / 0630 / a1.1.2 / b1.7.3 六锚） | ✅ 六锚实跑全过（2026-12-12，四策略全路线贯通；[b1.7.3 证据](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase1-b1.7.3/run-record.md)含 Test 身份勘误＋CLICK 早修取证；0630-1835 同族未跑） |
| Phase 2 | L2 picker 层（0.30 原类复用＋0.31+ 等价物）＋0130 容器形收口批 | ✅ 五锚实跑全过（2026-12-13，复用×2＋纯切×1＋重建×2；[锚 4 证据](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase2-in-20100110/run-record.md)含 RETARGET 首战＋v5～v15 视觉勘误链；[锚 5 证据](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase2-in-20100130/run-record.md)含 L2 入口换轨首例（0128 现靶灭失→ENTRY-on-runTick）＋DMG 伤害闸旁路首织（survivalWorld 单闸⇒TARGET＋DMG 成对）＋容器批 c1～c7（0124+ 容器形收口：CSLOT 点击仲裁＋WHEEL 偷轮两织入首战，h.l private 翻案；补齐官方未覆盖面新方块（1223 前）挂 Phase 5）） |
| Phase 3 | L3 容器层（b1.7.3 代盘）＋无包装 Container 代盘（0630×2/a1.1.2，容器系自 indev 连续）＋耐久抑制单点＋基岩/攻击原生门 | ✅ |
| Phase 4 | 去指纹化收口：路线 A 映射数据化（Ornithe tiny）＋路线 B 形状匹配兜底（丢失版本）＋通用容器引擎三代形全验（b1.6.6 beta 首靶／0130/0223 无包装代切引擎回归／b1.7.3 接入面对照）＋L3 gen 标签正名 unwrapped，案卷 §9.5 | ✅ 全批闭环（2026-12-14，[4C 证据](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase4c-20100223/run-record.md)含 b1.7.3 对照表；[design-container-engine](file:///e:/4k/github-projects/CreativeRedo/docs/architecture/design-container-engine.md)） |
| Phase 5 | 语义改判落地面：飞行回植＋放置不消耗（第一优先级）＋**覆盖扩段 b1.8～1.0.0 特性回扩**（耐久前移为主，盘/飞行原生零回植，逐项裁定）＋供给补齐/剔除等在册议题，见 [design-phase5](file:///e:/4k/github-projects/CreativeRedo/docs/architecture/design-phase5.md) | ⬜ 5A 文档批 ✅（717de12） |

---

## 💻 运行环境要求

### 1. Java（游戏侧与 agent 侧）

- **JDK/JRE 8**：老件 class 版本 49/50，Java 8 下反射 `defineClass`／`Unsafe`／无模块系统全开（案卷 §9.1 环境边界；Java 17+ 三处收窄，非目标环境）。

### 2. 实物 jar 基地

- `%APPDATA%\.betacraft\versions\`（考古仓同源实物）或 Attic 数据根；本仓库**不分发任何游戏 jar**。

### 3. 操作系统

- 构建脚本为 PowerShell 5（无三元、`${v}` 花括号纪律）；实跑验证 Windows。

---

## 🚀 如何构建与运行

### 1. 构建 agent

```powershell
# 下载校验 ASM → javac(JDK8) → 打 jar（含 Premain-Class 清单）
powershell -File java/agent/build.ps1

# 冒烟：Attic runtime harness（SHA1 闸门→dryRunLaunch→spawn，挂 agent 起 c0.30-c）
node integrations/attic/launch-smoke.cjs --dry-run        # 只核对 LaunchConfig
node integrations/attic/launch-smoke.cjs --timeout 600    # 实跑，日志落 integrations/attic/out/phase0-smoke/
```

注意：Classic 实物 jar 是 applet 形态（c0.30-c 全 jar 无 `main`、manifest 无 `Main-Class`），
`java -jar` 直启不成立——必须经启动器容器（legacyfix `AppletLauncher`）拉起，harness 已封装此通路。

### 2. 织入纪律（案卷 §9.1／§9.5 的工程化）

- **识别用 ASM**（`ClassVisitor` 流式扫字节，零类路径依赖，适配 transformer 首载即改）；**插入用 Javassist**（源码级重编译，绕开 `COMPUTE_FRAMES` 的 loader 可见性坑）。
- 栈帧策略：优先保持帧结构只 `COMPUTE_MAXS`；必须重算时以游戏 loader 喂 `ClassWriter`。
- 新类挂载：`appendToSystemClassLoaderSearch`（双亲委派→游戏代码可见）或 `defineClass` 进游戏 loader＋同包（拿 package-private）。
- 1231 类缺字段一律**影子状态**（agent 静态 Map），不碰类形状。

### 3. 仓库结构 (Repository Layout)

```text
CreativeRedo
├── plan.md                 路线图（L1/L2/L3 × 时代矩阵）
├── java/
│   └── agent/
│       ├── src/            premain/transformer/锚表加载/影子状态（JDK8，无 Maven/Gradle）
│       ├── build.ps1       一键构建（ASM 抓取＋SHA1 校验→javac→jar）
│       └── registry/fingerprints/   路线 A 锚数据：per-version JSON（母本=案卷 §2～§5 审计）
├── docs/
│   ├── architecture/       设计案卷（anchor-strategy / era-layers / weaving-discipline）
│   └── research/           指向姊妹仓案卷的证据链索引
├── tools/                  串扫/锚生成脚本（案卷 §8 方法学自动化，路线 B 前身）
├── integrations/attic/     启动通路与实跑归档（证据链落盘地）
└── LICENSE / README.md
```

---

## ❓ 常见问题（FAQ）

### Q1：和 MCWorldAgent 什么关系？

姊妹项目、同一架构范式与方法论：MCWorldAgent 接管**世界**（读档/写侧/命令通道），CreativeRedo 接管**创造供给**（控制器/背包/选块盘）。agent 织入、锚表、构建链直接沿用其已验证的工程壳。

### Q2：为什么不"恢复" 0.31+ 的原类？

因为**没有可恢复的实体**——界面类 1223-2 整类消失、入口 0128 删净、控制器 0110 起剥 `<init>`（案卷 §1.6）。本项目在 0.31+ 做的是**等价物重新实现**（外侧造类＋retransform 接线，§9.1）；0.30 是唯一能谈"恢复"的构建（类整套物理健在，连 -s 的 `e/d` 都与 -c 逐字节相同）。

### Q3：和 GameModeSwitch 的区别？

GameModeSwitch＝离线 jar 改写＋8 条硬编码混淆分支，且止步于**伪创造**（特权回活、供给已死，案卷 §6.2）。本项目＝运行期 agent＋锚数据化（路线 A）＋形状匹配兜底（路线 B，§9.5），并把供给层（L2/L3）做出来——这是历史上任何 modding 路线都没到过的面。

### Q4：支持哪些版本？

以 `java/agent/registry/fingerprints/` 登记表为准，**未登记即不支持**（承 MCWorldAgent 纪律）。规划覆盖：Classic 0.28～0.30（后期盘）→ Indev 1223～0223 → Infdev → Alpha → Beta 全时线 → **1.0.0**（2026-12-15 扩段）；≤b1.7.3＝回植面，b1.8～1.0.0＝看齐增量面（耐久抑制为主，盘/飞行原生）；L3 仅 0131 起；已丢失/无映射版本走路线 B 兜底（案卷 §1.7：c0.28 原始件无副本）。

---

## 📄 许可证与版权声明 (License & Copyright)

- 本项目仅供 Minecraft 历史版本研究、怀旧与技术交流使用。
- 源码采用 **[GNU General Public License v3 (GPL v3)](LICENSE)** 进行强制开源（与 MCWorldAgent 同许可）。
- **第三方内容免责声明**：
  - 本仓库**不包含、不分发任何官方 Minecraft 游戏 `.jar` 客户端包**；实物 jar 由 Betacraft/Attic 数据链落位本地数据目录。
  - 本项目所涉及的 Minecraft 游戏资产、商标与品牌版权均归 **Mojang Studios / Microsoft** 所有。
