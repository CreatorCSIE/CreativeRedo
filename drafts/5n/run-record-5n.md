# 5N 批目验 run-record（2026-12-21）

## 靶与窗
| 靶 | 窗 | 结论 |
|---|---|---|
| b1.0（早） | r01 渲染 AIOOBE → r02 下排失灵 → r03/r04 渲染炸 → r05 仍失灵 → r06/r07 坐标诊断（−999 坐实）→ r08 锚键竖线格式炸 → r08b **全数通过** | `engine shell opened (items=173 maxOffset=13)`＋下排拿起/放置/交换合并＋供给取给＋滑轮分页＋9 格回填＋飞行＋放置不消耗 |
| b1.3_01（中） | r01 **通过** | `creative backfill fired (lw\|b\|(Lfd;)V)`＋`installed via dz (reflectDirect)`＋`fly backport armed`＋shell/container opened×9 零异常 |
| b1.6.5（晚） | r01 **通过** | `installed via fh (reflectDirect)`＋`engine shell opened (items=197 maxOffset=16)`＋拖拽分选在位代目验过 |

## 炸点⑧修复链（b1.0 下排热键栏交互，全部入 commit）
1. **双槽号制误诊（r02→r05 弯路）**＝beta `ef`（Slot）两槽号字段语义不同：`d`（ctor arg2）＝库存局部
   下标（`ef.b()→fx.c(d)`，fx＝main[36]/armor[4] 两数组映射，传 72+i 绕进 armor 支＝r03/r04 渲染
   AIOOBE 实锤）；`a`＝容器槽号（原生 `addSlot` 自派列表下标 72..80，点击路读 `ef.a`）。
   修＝`ShellFactory.open` containerShim 热键栏 ctor 传 `i`（0..8），`a` 交原生自派。锚 `slotNumber=a`
   本就登记正确。
2. **真凶＝b1.0 独有原生越界 quirk**＝`fg.a(III)V`（mouseClicked）纵界判定 getfield 序列 `c,a,d,h,a,a`
   ——误读宽字段 `a` 非高字段 `h`，208 高盘下排 rel≥176 全判 −999 静默吞点击（r06/r07 实测 38+13 发
   坐实）。全 25 beta 靶扫＝仅 b1.0 带病（b1.0_01 起 `…a,h` clean；b1.4+ 高字段＝`i`）。
   修＝锚键 `clickBoundsQuirk:"a:(III)V"` 驱动 genGui 整体覆写（不调 super）→ `Core.onClick` 复原
   命中测试（rel 对槽 b/c ±1 容差＋纵界读 h）＋`mContClick` 反射直调容器 click（虚分派落壳覆写→
   supplyClick 仲裁→super 原生态机）。
3. **canPlace 分流＝no-op 勘正（本窗 a1.2.6 四件实证后改口）**：原判「壳 canPlace 恒 false＝放置/交换
   静默支」建立在**槽＝壳实例**的错误前提——事实＝`sh[2]` Slot 壳全代零实例化（`newSlot` 走原生
   `slotCtor`，面板槽＝原生实例），原生 canPlace 默认恒 true（b1.0 `ef.a(fy)`／a1.2.6 `dz.a(fp)`
   javap `iconst_1` 双证）＝原生态机 @157/@253 闸从未被我方关过。故炸点⑧真凶**唯修二 quirk 一条**；
   r05「canPlace 修后仍 −999」即自证。`genSlot` GRID 分流保留＝设计预留死码（注释已勘正）。
   连带结论：**Indev/Infdev/Alpha 无包装代 89 靶下排零隐患**——a1.2.6 窗拿起/放置/异 id 交换/
   同 id 合并四件实测全过＝机制自洽（静态曾误判「静默支」，实证翻案）。
4. **r08 格式坑留痕**＝锚键值走 `split()` 助手吃冒号格式（`a:(III)V`），竖线曾炸 r08＝已修。
5. 临时诊断（dbg click 打印）闭账后已摘除→重 build 绿＋SMOKE OK。

## 门状态（终版）
- 25/25 复产 ok=25 bad=0（22 直产＋b1.4 三靶判据收紧后复产）；金门 b1.6.6 新门 FAIL=0（47+11 键全等）
  ＋0130/0223/0110 双开关最严面 FAIL=0＋0420 零 diff；index 144；SMOKE OK: all anchors；build 绿（145 json 入 jar）。
- 三态：b1.0／b1.3_01／b1.6.5＝原始件（.attic，SHA1 对表）；目验窗日志＝integrations/attic/out/phase5n-*-rNN。
- 宁缺：containerDrag b1.0~b1.5 不产（b1.6+ 进口）；b1.2_02-20110517／b1.3_01-pcg＝用户裁定不做。
