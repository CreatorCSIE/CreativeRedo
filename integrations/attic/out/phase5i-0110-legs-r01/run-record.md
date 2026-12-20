# phase5i-0110-legs-r01 — 0110 两腿补齐（飞行＋放置不消耗）关账

- 日期＝2026-12-20；批＝5H-i 两腿批（用户裁定：「先把 0110 的那两个腿补齐，然后扩版按
  version-index.md 来（戒律补 AGENTS.md）」）。
- 靶＝in-20100110（sha1 A0B58472EBF12F7E562B09B8A51DCB4CACC57005，原始）。

## 产线（双路②三件套）
- `anchor_gen.py --jar 0110` → `drafts/5h/draft-0110-legs.md`：group_E flyRefs 12 键＋group_F
  placeRefs 8 键，**与 0111 逐键同谱**（0110/0111 同混淆字母表＝实证，仅隔一天无重命名）。
- 键值原样并入 0110 锚（legs.py 制式零手改）；sneakInputField 负事实同 0111 条
  （该代 MovementInput 仅 2float＋jump＝FlyHooks null 容忍路，潜行下降自然缺省非缺陷）。
- 放置扣料时代形态注（L1 notes ②canPlace 闸灭失）＝原生面记录，与 place 腿
  （创造态 stackSize 免扣＝b1.8 进口制式）不冲突——两注并存留痕。
- AnchorSmokeTest expect 0110＝2→5（INSTALL＋RETARGET＋PLACE＋FLY×2）→ SMOKE OK 全锚。

## 实跑
- WROTE client/d×2（INSTALL＋PLACE placeHost）∥ client/g/a×1（FLY spTick）∥
  client/c/c×1（RETARGET）∥ a/a/b×1（FLY superTick）＝5 注入点；`fly backport armed`。
- 用户目验＝**通过**（双击跳起飞／放置不扣堆／盘面正常）。

## 同批纪律
- AGENTS.md 补**扩版母表戒律**（用户裁定 2026-12-20）：扩版清单/顺序/命名以考古仓
  `indexes/version-index.md` 为母表；本地 jar 只作实跑弹药；母表外 dev/变体默认不产锚。
- 议题池「0110 两腿」＝本窗销账。
