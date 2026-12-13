# Phase 3 批 3A 实跑记录 — 耐久抑制 GATE（三锚织入面）

> 验收对象：spec [phase3-l3-container.md](file:///e:/4k/github-projects/CreativeRedo/specs/phase3-l3-container.md) §3 条款 4／§5-1／§6
> 日期：2026-12-13 ｜ 结果：**三锚织入面全 PASS，分级 B**（行为面延后 3B 回验升 A，见「口径裁定」）

## 口径裁定（用户实跑勘定，2026-12-13）

三锚（inf-0630×2／a1.1.2／b1.7.3）**无工具获取现实路**：L2 picker 系容器批未建（本批 3B/3C 才供件）；
**瞬破不生成掉落＝b1.8 创造同形时代语义**（合成路断在拿不到原木）；地牢箱 loot 无镐、无 /give 通道。
⇒ 3A 实跑只认**织入面**（GATE 单点 WROTE＋零异常）＝证据分级 **B**（字节码＋实跑闭环）；
行为面（创造态耐久不累加）**待 3B 创造盘拿到木镐后回验升 A**——回验项：木镐（耐久 ~60）连续挖石
不累加不损毁；对照面=生存控制器在位（未装创）照常扣。

## 环境（三锚共用 harness）

| 项 | 值 |
|---|---|
| JAR | `inf-20100630-1340.jar`（121FFF41…547B）／`a1.1.2.jar`（F9B4B66F…6105）／`b1.7.3.jar`（43DB9B49…BB45），闸门 SHA1 全 match |
| Java／Agent | JDK 1.8.0_202；CreativeRedo ＋ legacyfix(26.12-attic.6) ＋ l10n 共存 |
| 启动通路 | `launch-smoke.cjs --version <ver> --sha <sha> --out out/phase3a-<ver> --timeout 900`（逐锚） |

## 织入记录（damageItem＝`hw.b(I)V`／`ev.b(I)V`／`iz.a(ILsn;)V` 单点）

| 锚 | GATE 命中 | 同批既有行 | 异常 |
|---|---|---|---|
| inf-20100630-1340 | **`WROTE hw (1 method(s))`** | `WROTE aw`＋`WROTE gi`＋installed(r) | 零 |
| a1.1.2 | **`WROTE ev (1 method(s))`** | `WROTE dm`＋`WROTE jq`＋installed(jq) | 零（SSL 行＝legacyfix 取皮肤外网噪声，非 CreativeRedo） |
| b1.7.3 | **`WROTE iz (1 method(s))`** | Phase 1 五点（Minecraft/gs/nb/rq/fj）＋installed(fj) | 零 |

- GATE 注入体＝`damageItem` 法体首插「`CreativeRedoHooks.creativeActive()`⇒RETURN」（void 签名三锚全 `)V`；只改方法体，AGENTS.md 织入 2 合规）。
- 形状验证＝体内 `PUTFIELD <ItemStack>.d:I`（案卷 §9.5 damageItem 指令形状锚），不符整类作废（RETARGET 同款保守）。
- 门态复用 Phase 1 `active` 总闸（installed 在场即真；多实例串态风险 spec §7-4，Phase 4 统一处理）。
- b1.7.3 委托变体（`a(Lls;)V`/`a(Lls;Lgs;)V`）未注——单点罩面以 damage-tag 案 §2 为准，3B 回验若见旁路再勘（spec §7 留案）。

## 冒烟与构建

- build 全绿；冒烟八锚 PASS：GATE 新计数 0630×2=3 点、a1.1.2=4、b1.7.3=6（expect {0,1,0,2,3,3,4,6}）。
- inf-20100630-1835 同谱实证（本窗 javap：`hw public final`＋`b(I)V` 体内 `PUTFIELD d:I` 两处）＝冒烟 3 点 PASS，实跑承「同族未跑」口径挂本批 -1340 兼证。

## 证据文件

- 逐锚日志：`../phase3a-inf-20100630-1340/`、`../phase3a-a1.1.2/`、`../phase3a-b1.7.3/`（game-stdout/stderr）。
- 原始日志含账户名行，不随日志入库；本记录走 `git add -f`。

## 结论

3A 耐久抑制**织入面三锚全过（B 级）**；行为面回验条款已钉（3B 木镐项）。
下一步：3B＝b1.7.3 创造盘（Container 代主目标，三件套＋ENTRY＋b1.8 纹理内置切片），落地后顺带升验 3A。
