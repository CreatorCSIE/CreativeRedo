# Phase 3 批 3B 实跑记录 — b1.7.3 创造盘（Container 代主目标）

> 验收对象：spec [phase3-l3-container.md](file:///e:/4k/github-projects/CreativeRedo/specs/phase3-l3-container.md) §3 条款 2/3/5、§4、§6
> 日期：2026-12-13 ｜ 结果：**全过，分级 A**（织入面＋行为面闭环；3A 耐久行为面回验同步升 A）

## 环境

| 项 | 值 |
|---|---|
| JAR | `b1.7.3.jar`（43DB9B49…BB45），闸门 SHA1 match |
| Java／Agent | JDK 1.8.0_202；CreativeRedo ＋ legacyfix(26.12-attic.6) ＋ l10n 共存 |
| 启动通路 | `launch-smoke.cjs --version b1.7.3 --sha 43DB9B49… --out out/phase3b-b1.7.3-rNN --timeout 900` |

## 织入记录（r03 终态，8 点全中）

| 类 | 种别 | 说明 |
|---|---|---|
| `WROTE net/minecraft/client/Minecraft (2)` | CLICK＋ENTRY | `a(I)V` 首插创造态 W=0；`k()V` 键分支 new ue→display 指令对换 `ContainerScreens.open` |
| `WROTE gs (1)` | HURT | EP 免伤（Phase 1 既有） |
| `WROTE nb / rq / fj (各1)` | INSTALL | 控制器安装点（Phase 1 既有；实际生效＝rq） |
| `WROTE iz (1)` | GATE | `a(ILsn;)V` damageItem 首插创造态早退＝耐久抑制单点 |
| `WROTE px (1)` | **TARGET** | `a(F)V` 吞 `instanceof pj+IFNE` 换发 POP＝实体索敌解锁（见「攻击缺陷批」） |

零异常栈；生存对照（未装创）E 键开原生背包不误伤。

## 实装面（agent 侧）

- **Cr 三件套**：`CrGuiCreative extends id`（176×222 b1.8 背景＋滚动条＋滚轮/拖条分页＋`Item selection` 标题）、`CrContainerCreative extends dw`（doClick 覆写＝创造槽无限语义：左键+1／右键−1／空光标拿整组／shift 拿满堆；快捷栏 9＋背包 27 走原生槽）、`CrCreativeInventory implements lw`（72 槽 tmp＋`gm.c` 方块表＋`gm.items` 物品表自遍历供给，64/页）。关屏 onGuiClosed＝tmp 清空＋光标归零。
- **签名 jar 搬迁坑**（本窗定案）：b1.7.3 系 Mojang 签名 jar，同 loader 混装未签名默认包类＝`SecurityException`——Cr 类构建期 **`CrRelocate.java` ASM 搬迁**至 `com/creativeredo/agent/`（含 StackMapTable 帧重写），LinkCheck（真 jar＋lwjgl 无 stubs）全通。
- **纹理通路（v2 裁定兑现）**：`b1.8.jar`（SHA1 闸 `3139E9C2…`）→ `allitems.png (0,0)-(176,224)` 裁片＋256×256 条目表 → jar 内 `/gui/cr_creative.png`（钉值 `db39eaa7…`）；`era-native` 兜底分支在位。

## 行为面验收（用户实跑，2026-12-13）

| 项 | 结果 |
|---|---|
| E 键开创造盘（b1.8 外观/分页/无限取出/shift） | ✅ |
| **耐久不累加**（木镐挖石，瞬破不掉耐久） | ✅ ⇒ **3A 行为面回验通过，升 A** |
| 攻击实体（TARGET 后：锁怪/掉血/击退） | ✅ |
| 生存回归（原生背包/箱子开合） | ✅ |
| 瞬破不生成掉落 | 时代语义在册（b1.8 同形，非缺陷） |

## 攻击缺陷批（3B 行为面回验暴露→同窗闭环）

根因＝**b1.7.3 原版 Test 残留口**：`px.a(F)V@428 instanceof pj+IFNE` 封锁实体 raytrace（左键只挥臂）；
`@103 instanceof pj+IFEQ`＝reach-32 门保留（b1.8 同语义）。归因裁定（用户 2026-12-13）：借控制器身份位
补齐实体索敌＝恢复创造应有语义面，非加特性（spec §5-2 条款）。新种别 TARGET 入锚表
`entityTargetMethod: px|a|(F)V`，形状不符整类作废。

## 挂账（用户裁定，不阻塞本批）

- **供给表隐藏方块**：`gm.c` 全量自遍历致 fire/water/bed/portaltorch/xp 等「方块有物品无」条目以方块形态进盘（b1.8 蓝本靠人工清单规避）。后续口径三选一待裁定：全滤／转 `Item.itemsList` 物品形态／保留沉底。改点在 `CrContainerCreative` 供给段，属 3B 尾巴。

## 轮次史

- r01：开屏成功；`display` 反射解析 bug（描述符去 `L` 前缀误匹配）。
- r02：bug 修，行为面验收暴露攻击缺陷（耐久/盘全过）。
- r03：TARGET 入织（`WROTE px`），攻击面复验通过＝行为面收口。
- r04：渲染修正两项（用户实跑勘定）——①标题阴影：`sj.a(SIII)` 系带阴影重载（x+1/y+1 偏移自调，javap 实证），k() 改调无阴影 `sj.b(SIII)`；②滑块变暗：原在 `super.a()` 后绘制吃基类尾段 GL 态，改随背景层 `a(F)V` 同绘（b1.8 蓝本同位）。复验通过＝本批收口。

## 证据文件

- 逐轮日志：`../phase3b-b1.7.3-r01/`～`-r04/`（game-stdout/stderr；原始日志含账户名行不入库）。
- 本记录走 `git add -f`。

## 结论

3B＝b1.7.3 创造盘 **A 级收口**（Container 代骨架＋ENTRY＋TARGET＋纹理链全活）。
下一步：3C＝无 Container 代（0630-1340 首战→a1.1.2 复用→0630-1835 抽查；carriedStack 自持预案见 spec §7-2）。
