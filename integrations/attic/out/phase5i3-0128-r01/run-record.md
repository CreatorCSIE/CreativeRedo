# phase5i3-0128-r01→r05 — 5I-3 五法代靶 in-20100128-2304（勘正链全录）

- 日期＝2026-12-20；批＝5I-3（0128/0129＝合成引入窗五法代，group_Q 扩面产线命中）。

## 炸点链（三轮实跑窗取证）
- **r01**（用户目验指认＝「生存模式物品栏＋缺飞行腿，放置不消耗正常」）：
  `SKIP g/a.a(Lnet/minecraft/a/b;)V: WHEEL shape not confirmed (class untouched)`——
  WHEEL 注册盲挂 `l2EntryMethod` 宿主（0130 制式＝轮读点在 runTick），本靶 ENTRY 宿主＝
  玩家类 g/a 无 `Mouse.getEventDWheel` 读点（javap 实锤读点＝主类 d.f()V）⇒形状必不符⇒
  整类作废连坐 ENTRY＋FLYTICK＝按 I 落回原生生存物品栏＋飞行失效。
- **r02**（wheelHost 锚键落地后）：WHEEL 迁主类 d（WROTE d 3 法✓），暴露第二炸点
  `SKIP g/a: ENTRY shape not confirmed`——entrySwap 统一模型硬编主类宿主形
  （GETFIELD mainClass.f1 中转），本靶实物＝**合成代宿主形**（javap：`ALOAD 0; GETFIELD af→mc
  透发; NEW b/a; DUP; ALOAD 0; GETFIELD M 库存; ALOAD 1 合成库存; INVOKESPECIAL (LI;LI;)V;
  INVOKEVIRTUAL d.a(Lb/l;)V`）⇒不符。
- **r03**（phost 机落地后，全绿）：WROTE d (3)＝INSTALL＋PLACE＋WHEEL；WROTE b/x (1)＝CSLOT；
  **WROTE g/a (2)＝ENTRY＋FLYTICK**；WROTE a/b/b (1)＝FLYMOVE；`Creative installed`＋
  `fly backport armed`；零 SKIP/VerifyError/Exception。

## 修复面（数据化戒律自洽）
- 新锚键 `containerRefs.wheelHost`（轮读点真宿主）＝anchor_gen v3 产线直出＋锚 JSON 在册；
  AnchorTransformer WHEEL 注册＝wheelHost 在登优先否则回退 l2EntryMethod（0130 制式零回归）。
- entrySwap phost 机＝宿主≠主类时按合成代形匹配；换发 `open(mc_pt, inventory, null, version)`
  ＝与 0130 形同栈效（透发 mc＝首实参，静态栈效对榫＋JVM 实加载零 VerifyError）。
- 冒烟门补两面＝wheelHostOk（宿主法在＋体内轮读点）＋containsPhostSeq（七指令严格邻接）——
  拦本次「序检松⇒烧窗」代差。金门回归 0130/0223 双 FAIL=0；SMOKE OK 全 46 锚。

## 验收状态（r03 时点——后被下节翻案，盘面实未开）
- 织入＋类加载＋形状门＝全绿（r03 日志在册）。
- 盘面目验（进世界按 I＋飞行双击）＝待用户晨验；窗重开命令＝
  `node integrations/attic/launch-smoke.cjs --version in-20100128-2304 --sha 3F2418F906D438B26AE6C9DBBADF3942F5845504 --timeout 900 --out out/phase5i3-0128-r04`。
- 三态＝原始（version-index Indev 表已存档行）。

## 晨验翻案（r04→r05＝fix-forward 批，真根因收口）
- **r03 假绿实锤**：用户晨验指认「还是缺创造模式物品栏（飞行已修）」——phost 机换发成功
  但 **g/a.a(LI;)V＝死码**（全 jar 无调用方；唯一 NEW b/a＝GuiInventory 处即该法自身）⇒
  织入永不执行＝盘面不开。r03「WROTE g/a (2)」绿＝形状绿、语义零（教训＝死码形织入
  冒烟门拦不住，须回字节码调用面取证）。
- **真 I 键入口**（javap 实锤 d.f()V @633-648）：`NEW b/x; GETFIELD d.f→g/a; GETFIELD g/a.M
  库存; INVOKESPECIAL b/x.<init>(Lnet/minecraft/a/b;)V; INVOKEVIRTUAL d.a(Lb/l;)V`＝
  与 0130 统一模型完全同形（宿主＝主类、ctor 单参）——phost 面整体作废。
- **真根因＝生成器**：group_Q egs 候选＝`subs_of(G)` 不含 G 本体⇒b/x 自身 (LI;)V ctor 不入
  候选⇒主类无命中⇒字段型回退误中死码。修＝egs 含 `[G]`（唯一性命门自拦歧义）；重产后
  ENTRY＝`d|f|()V`、gui＝`b/x`、ctor＝`(LI;)V`、**wheelHost 键自然消失**（读点已在 entry
  宿主体内＝不登制式）。
- **回退面**：AnchorTransformer phost 机（flag＋replay 支＋两条 visitXxx 规则）＋
  AnchorSmokeTest containsPhostSeq＋phost 门＝全删（戒律＝不留假设性代码；wheelHost
  注册面保留＝后续靶仍可用）。
- **r04 窗**：换发已通（`d.f()`→`ContainerScreens.open` 栈可追）＋新炸点＝
  ShellFactory.genInv NPE——五法代 invMethods 无 getDec（锚表负事实在册）而壳工厂无条件
  产转发法⇒表驱动裁剪修复（limit/changed/useable 同例制式）。
- **r05 窗（收口）**：WROTE d (4)＝INSTALL＋ENTRY＋WHEEL＋PLACE；WROTE b/x (1)＝CSLOT；
  WROTE g/a (1)＝FLYTICK；WROTE a/b/b (1)＝FLYMOVE；`Creative installed`＋`fly backport
  armed`；零 SKIP/VerifyError/Exception；**用户目验通过**（盘面渲染＋交互）。
- 门复跑＝SMOKE OK 全 46 锚（0128 expect 5）；金门 0130/0223 回归双 FAIL=0；
  13 已入库锚 git diff 零变化。
