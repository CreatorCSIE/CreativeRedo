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
- [ ] 实跑窗×N（**后续口令启动；开窗前先确认用户在场**；优先级＝in-20100104-2258 原始件首测）
- [ ] run-record-5o＋commit（--author "CreatorCSIE <wscbak@126.com>" -F drafts/5o/commit-msg.txt；
      **本批静态收口＝暂不 commit，待窗口令一并落**）

## 宁缺/留痕
- 20 无 jar 版（Indev 18＋inf-20100413-1951＋a1.2.0-2051）＝零实物不可产锚，永不入表（真源准入红线）。
- 高仿件验收语义＝「还原版特性对齐」，notes 必留「高仿（mod 还原，非原始字节）」痕。
- in-20100104-2258＝本批唯一原始件，窗优先级最高。
