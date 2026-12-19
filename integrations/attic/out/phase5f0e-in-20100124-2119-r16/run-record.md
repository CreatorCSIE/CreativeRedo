# run-record — 5F-0e 定版窗 r16（in-20100124-2119，mod 件转正对象）

- jar＝`%APPDATA%\.attic\versions\in-20100124-2119.jar` SHA1=`3E2763615B4EFA0A35A5E03428FB4CD77A83672F`（gate 命中复用）
- agent＝out/creativeredo-agent.jar（r16 制式：影子光标＋ghost＋SupplyCell 槽号恒 0＋热键栏三分＋窗外落地＋COMPUTE_FRAMES 版本门控）
- 冒烟＝29 锚全 PASS（含 rebuild 形制 CSLOT 三面断言）

## 织入证据（game-stdout.log）
- `WROTE net/minecraft/client/d (2)`／`g/a (1)`／`b/s (1)`（CSLOT 宿主＝COMPUTE_FRAMES 重帧，v52 件）／`c/c (1)`／`a/b/b (1)`
- `rebuilt picker opened (com.creativeredo.agent.PickerScreen0124)` 多次；**零 FAILED／零 VerifyError／零 dropStack 报错**

## 目验结论（用户 2026-12-19）
- r14「基本通过」＋窗外丢弃语义项真源裁定（b1.8 GCC L63-80＝生成掉落物实体，左整栈/右拆 1）
- r16 修复后「**通过**」＝渲染一致＋功能一致双对齐关账

## 勘正链摘要（详案卷 §3c 5F-0e 收口条）
r03 混合形→r04 0130 形判死→r06 容器骨架交付→r07/r08 StackMapTable v52 炸（COMPUTE_FRAMES 门控修）
→r09 光标自绘炸（ghost 制式修）→r10 放置语义（释放制）→r11 标题字面/槽号越界→r12 换栈+无阴影腿
→r13 同 id 合并+全 72 可选→r15 drop 法父类声明（继承链遍历修）→r16 关账。

## 附带（同批 0130 对比测试产出）
- 0130 增数 bug 根修＝`Core.invGet` 共享引用→copyStack；clickSink 别名守卫（bugtest-r03 窗零 ALIAS，装载干净）
- 数据化裁定双立项＝design-5f0f-engine-indev.md＋design-picker-engine.md（AGENTS.md 盘路数据化戒律在册）
