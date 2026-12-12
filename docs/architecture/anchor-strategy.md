# 锚表设计（路线 A 数据格式草案）

> 母本＝[创造模式考古案](file:///e:/4k/github-projects/minecraft-verification-analysis/minecraft-creative-mode-0.30-to-alpha-decay-analysis.md)
> §2～§5 逐构建审计；格式对齐 MCWorldAgent `registry/fingerprints/` 惯例。
> 代码内禁止硬编码混淆名（AGENTS.md 锚表纪律）。

## per-version JSON 字段面（Phase 1 定稿）

```json
{
  "version": "in-20100110",
  "indexState": "原始",
  "jarSha1": "A0B58472EBF12F7E562B09B8A51DCB4CACC57005",
  "era": "indev",
  "layers": {
    "L1": {
      "mainClass": "net/minecraft/client/d",
      "controllerBase": "c/a",
      "creativeClass": "c/c",
      "creativeCtor": false,
      "flagField": "b:Z",
      "mcField": "a:Lnet/minecraft/client/d;",
      "strategy": "allocateInstance+manualFields"
    },
    "L2": {
      "screenBase": "net/minecraft/client/b/g",
      "inventoryClass": "net/minecraft/a/a/b/a",
      "slotsShape": "ItemStack[]|int[]",
      "paletteSource": "Block.blocksList"
    },
    "L3": {
      "available": false,
      "reason": "GuiContainer 未出生（<20100131，案卷 §1.7）"
    },
    "wear": { "suppress": false, "anchor": null }
  },
  "provenance": "案卷 §2.1/§3.2/§6.2 行锚"
}
```

## 判定规则

- `strategy` 枚举＝案卷 §9.2 表逐断点：`directCtor`（0.30）／`allocateInstance+manualFields`（0.31～0414）／`shadowFlag`（1231）／`bodyFix`（0110+ 伪创造修正）／`reflectNewInstance+putfield`（Alpha/b1.x）。
- `L3.available` 出生线＝0124-2（`gui/Slot.java`＋`GuiChest` 双 IInventory 桥＋`GuiInventory.mouseClicked` 点击状态机，出生区间串扫 (0122, 20100124-2119]，案卷 §1.7）；0131 重构为 `gui/container/GuiContainer.java`（手持 ItemStack＋合并/拆分）——0124-2～0128 锚记 `model:"heldSlot"`，0131+ 记 `model:"heldStack"`；`wear.suppress` 出生线＝0131（damage-tag 案 §2 引入窗）。
- 每字段必须可对回案卷节号或树/jar 行锚；无锚字段不得入表。
- 无映射/丢失版本（如 c0.28）：`provenance` 记 `routeB-shape`，锚由形状匹配器现场推导（Phase 4）。
