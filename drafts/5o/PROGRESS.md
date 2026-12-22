# 5O（Indev/Infdev/Alpha 缺口 47 靶）批现场 PROGRESS（2026-12-21 开工）

## 批定位（用户裁定 2026-12-21：扩，但本批只做静态功夫）
- 母表对账缺口＝三段 67 版 → 按实物分层：**1 原始（in-20100104-2258，母表「已存档＋原始 jar」）
  ＋46 高仿（丢失版但本地有高仿还原 jar，2026-12-19 裁定可转正验收）＋20 无 jar（不可扩，宁缺）**。
- 47 靶分布：Indev 33（含原始 1）／Infdev 4／Alpha 10。targets.tsv 已落（47/47 本地在位＋SHA1 闸）。
- **本批范围＝静态产线**：产锚→merge→index→build→冒烟→金门回归；**实跑窗与目验、run-record、
  commit 全部留待后续口令**（高仿件窗＝验收面，须逐件三态入锚 notes 留痕）。

## 产线制式备查
- 产＝`bash drafts/5o/gen_all.sh`（5M 制式：anchor_gen group_Q 自动代形＋`--alpha-backfill`，
  无 `--beta-shape`；Indev 0124 前 picker 面／0124 后 container 面＝生成器自判）。
- 金门回归＝b1.6.6 新门 FAIL=0＋0130/0223/0110 双开关最严面＋0420 零 diff（判据未动应全绿，跑证）。
- merge＝era 按段（indev/infdev/alpha，对照 5I/5J/5M 在册件字段形制）；高仿件 indexState＝「高仿」
  （对照 5G 窗 0111/0122/0124-1 转正先例制式）。
- 冒烟＝build.ps1→javac -encoding UTF-8 AnchorSmokeTest→java …AnchorSmokeTest .attic/versions
  （expect 键数按代际同 5M/5I 制式，高仿件形制漂移＝实况校正）。

## 状态
- [x] 母表对账（67 缺口分层：1 原始＋46 高仿＋20 无 jar）
- [x] targets.tsv 47 靶＋SHA1 闸（47/47 在位；坑＝tsv 须 LF，CRLF 曾致 47 全挂 OSError 22）
- [x] 全产 ok=47 bad=0（代形分布：container 30／picker 14／L2 零产 3＝0040/2154/2258 早 0.31
      盘判据 miss＝native 块宁缺留痕，L1 装创面在册可用）
- [x] merge 47 入 registry（144→191）＋index.json 重建＋build（192 json 入 jar）
      ——merge 制式勘正：高仿 inf/alpha 件供源实判＝**blockList**（还原件注册表形状≠原始件
      blockScan，生成器按实物判＝「有真源方可引」正解，勿硬套代际预期）
- [x] 冒烟 **SMOKE OK: all anchors（191）**（47 新靶 expect 实况采集轮校正：早 0.31＝3／
      picker 代 4~7／container 代 6~9／alpha 高仿 9~11；含 L2/L3 形状门）
- [x] 金门回归：b1.6.6 门复跑 FAIL=0；0130/0223/0110/0420＝判据未动（anchor_gen.py 本批零改动）
      ＝5N 门状态自动承接
- [x] 实跑窗（2026-12-22 口令启动，抽查轮四窗全 PASS 闭账：2258 原始 r02＋0128-2200/0325-1545/a1.0.8 高仿代表窗；详见「实跑窗记录」节＋run-record-5o.md）
- [ ] run-record-5o＋commit（--author "CreatorCSIE <wscbak@126.com>" -F drafts/5o/commit-msg.txt；
      **本批静态收口＝暂不 commit，待窗口令一并落**）

## 判据扩形（2026-12-22，2258 实跑窗案）
- 用户目验纠偏：2258 E 键出原生库存＝**我方 picker 未注入**（该版属 0.27~0124 picker 语义段，
  盘＝引擎前植面，非原生资产——0104 原生无 Select block 屏不影响回植资格）。
- 根因＝`_pair_cands` 要求 K 有 `<init>(I)V`，早 0.31（≤0104）ItemStack 四 ctor＝(LB;)V/(LB;I)V/
  (II)V/(LK;I)V 无 (I)V＝strict 零候选整层 miss。入口三判据（base/display/retarget）本就全过。
- 修＝放宽兜底支（strict 空才跑，命中即 stackCtorDesc="(LB;)V"＋stackWriteMode="blockCtor"＝
  PickerHooks 1231 先例路）；金门回归＝0110 全 40 键 PASS＋b1.6.6 gold_beta FAIL=0（strict 非空
  早退＝在册靶输出逐字节不变）；0130/0223/0420 对在册 diff＝draft ⊃ 在册（backfill/supply 手工
  面缺键＝5N 同款豁免噪声，非回归）。
- 复产：2258/2154＝rebuild 全形（pickerRefs 10＋rebuildRefs 23＋blockCtor）；0040 维持零产＝
  2009-12-23 构建早于库存更新、无库存基座（真源如此，非判据缺口）。
- 冒烟：两件 expect 6→7（retarget 路在位）→ **SMOKE OK: all anchors**。

## 实跑窗记录（2026-12-22 抽查轮）
- **in-20100104-2258（原始件）r02＝PASS 闭账**：picker shell CrPicker_in_20100104_2258＋
  engine picker opened (RETARGET)×2 日志坐实；判据扩形生效实锤（r01 暴露未注入→已修）。
- **in-20100128-2200（高仿·Indev container 代）r01＝PASS 闭账**（out/phase5o-0128-2200-r01）：
  E 开 container 盘／取给／下排三件／分页／回填／飞行／放置不消耗全过。
  用户留痕＝盘内方块列表仍旧语义（blockList 非扫 ID）——**非缺陷**：原始同代件
  （0128-2304/0130/0223）锚面全＝blockList＝Indev 代真源形制；blockScan＝Infdev 代起语义，
  按代际戒律不回植 Indev 靶。结论已入锚 notes。
- **inf-20100325-1545（高仿·Infdev）r01＝PASS 闭账**（out/phase5o-0325-1545-r01）：
  E 开 container 盘／取给／下排三件／分页／回填／飞行／放置不消耗全过。
  用户留痕＝方块列表仍旧语义（blockList 非扫 ID）——本件供源实判＝blockList 在册
  （merge 制式勘正：还原件注册表形状≠原始 Infdev blockScan），非引擎缺陷，已入锚 notes。
- **a1.0.8（高仿·Alpha）r01＝PASS 闭账**（out/phase5o-a108-r01，截图留证）：
  E 开 container 盘／取给／下排三件／分页／回填／飞行／放置不消耗全过（无 −999 槽区 quirk）。
  用户留痕＝盘内方块列表明显更少（约 33 枚 vs 原始 Alpha blockScan 全 ID 面）＝还原件
  供源实判 blockList 形制，非引擎缺陷，已入锚 notes。
- 抽查轮收口（2258 原始＋0128/0325/a108 三高仿代表窗全 PASS）→ 见 run-record-5o.md。

## 议题池（待裁定，未启动）
- **高仿件供源升级 blockScan**：inf/alpha 高仿窗用户两度留痕「列表旧语义（非扫 ID）」——
  原始 Infdev/Alpha 真源＝blockScan，还原件注册表若暴露完整 id→Block 数组，引擎可改走
  扫 ID 路补全列表（＝向原始代语义对齐，非自创）。须先裁「验收语义＝还原版对齐 vs
  原始代语义补全」方可动产锚/引擎，本批不动。

## 宁缺/留痕
- 20 无 jar 版（Indev 18＋inf-20100413-1951＋a1.2.0-2051）＝零实物不可产锚，永不入表（真源准入红线）。
- 高仿件验收语义＝「还原版特性对齐」，notes 必留「高仿（mod 还原，非原始字节）」痕。
- in-20100104-2258＝本批唯一原始件，窗优先级最高。
