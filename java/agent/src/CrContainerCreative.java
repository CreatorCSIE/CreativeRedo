/**
 * b1.7.3 创造容器（Phase 3 spec §3 条款 2／§4，蓝本＝b1.8 ContainerCreative）：
 * extends 游戏 dw——9×8=72 创造槽（全局号 0-71，tmp 库存）＋9 快捷栏槽（72-80，
 * 玩家 ix 引用，槽号＝ix 索引 0-8）。doClick 覆写＝创造槽无限语义（b1.8
 * GuiContainerCreative.func_35309_a 同形：同 id 光标 左键+1/shift 满堆/右键-1，
 * 空光标 copy 堆/shift copy 满堆），快捷栏 shift＝直转背包 9-35（b1.8 无此支，
 * spec §6 验收「shift 转移入背包」增补，差异记 run-record）；其余槽走基类状态机。
 * 点击全本地（GUI 直调本容器，绕开 ob.windowClick 包链——本窗 javap 实证 SP 的
 * ob.a(IIIZLgs) 本就不发包，MP xk 才发 qs；创造盘系 SP 场景件，双保险）。
 * 名单数据源＝gm.c（itemsList[32000]）自遍历 1 起非空项（spec §3 条款 5；方块以
 * ItemBlock 同表在册——本窗勘误 gm=Item/uu=Block）。
 */
public final class CrContainerCreative extends dw {

	static final CrInventoryCreative TMP = new CrInventoryCreative();
	private static final int CREATIVE_SLOTS = 72;

	private final java.util.List<Object> items = new java.util.ArrayList<Object>();
	private final gs player;

	public CrContainerCreative(gs player) {
		this.player = player;
		for (int i = 1; i < gm.c.length; i++) {
			if (gm.c[i] != null) {
				items.add(new iz(gm.c[i]));
			}
		}
		for (int row = 0; row < 9; row++) {
			for (int col = 0; col < 8; col++) {
				a(new gp(TMP, col + row * 8, 8 + col * 18, 18 + row * 18));
			}
		}
		for (int i = 0; i < 9; i++) {
			a(new gp(player.c, i, 8 + i * 18, 184));
		}
		fillPage(0.0F);
	}

	public boolean b(gs p) {
		return true;
	}

	/** 勘正分页式（AGENTS.md 戒律＋b1.6.6 引擎 r07 用户实证行级跟手）：
	 *  maxOffset=ceil(size/8)-9＝可滚行数；≤0＝单页禁滚。旧式 size/8-8+1 系
	 *  b1.8 原式在册缺陷变体（末 scroll 越界＋单页抖动），禁作语义真源。 */
	int maxOffset() {
		int rows = (items.size() + 7) / 8;
		int m = rows - 9;
		return m < 0 ? 0 : m;
	}

	void fillPage(float scroll) {
		int pages = maxOffset();
		int off = pages == 0 ? 0 : (int) (scroll * pages + 0.5D);
		if (off < 0) {
			off = 0;
		}
		for (int row = 0; row < 9; row++) {
			for (int col = 0; col < 8; col++) {
				int idx = col + (row + off) * 8;
				TMP.a(col + row * 8, idx < items.size() ? (iz) items.get(idx) : null);
			}
		}
	}

	public iz a(int slotId, int button, boolean shift, gs p) {
		if (slotId >= 0 && slotId < CREATIVE_SLOTS) {
			infiniteClick(slotId, button, shift, p);
			return null;
		}
		if (shift && slotId >= CREATIVE_SLOTS && slotId < CREATIVE_SLOTS + 9) {
			shiftToBackpack(slotId);
			return null;
		}
		return super.a(slotId, button, shift, p);
	}

	/** b1.8 func_35309_a tmp 支同形（光标堆经 ix.i()/b() 读写）。 */
	private void infiniteClick(int slotId, int button, boolean shift, gs p) {
		ix inv = p.c;
		iz cursor = inv.i();
		iz shown = ((gp) e.get(slotId)).a();
		if (cursor != null && shown != null && cursor.c == shown.c) {
			int max = cursor.c();
			if (button == 0) {
				if (shift) {
					cursor.a = max;
				} else if (cursor.a < max) {
					cursor.a = cursor.a + 1;
				}
			} else if (cursor.a <= 1) {
				inv.b(null);
			} else {
				cursor.a = cursor.a - 1;
			}
		} else if (cursor != null) {
			inv.b(null);
		} else if (shown != null) {
			iz copy = shown.k();
			if (shift) {
				copy.a = copy.c();
			}
			inv.b(copy);
		}
	}

	/** 快捷栏 shift→背包：同 id+damage 并堆（上限 iz.c()I）优先，再空槽 9-35，
	 *  兜底其余快捷栏空槽；直改 ix.a（SP 同对象语义，承本窗「SP windowClick 零包」实证）。 */
	private void shiftToBackpack(int slotId) {
		gp slot = (gp) e.get(slotId);
		iz stack = slot.a();
		if (stack == null) {
			return;
		}
		ix inv = player.c;
		int max = stack.c();
		if (max > 1) {
			for (int i = 9; i < 36 && stack.a > 0; i++) {
				iz here = inv.a[i];
				if (here != null && here.c == stack.c && here.i() == stack.i() && here.a < max) {
					int move = max - here.a;
					if (move > stack.a) {
						move = stack.a;
					}
					here.a = here.a + move;
					stack.a = stack.a - move;
				}
			}
		}
		if (stack.a > 0) {
			for (int i = 9; i < 36; i++) {
				if (inv.a[i] == null) {
					inv.a[i] = stack;
					slot.c(null);
					return;
				}
			}
			int self = slotId - CREATIVE_SLOTS;
			for (int i = 0; i < 9; i++) {
				if (i != self && inv.a[i] == null) {
					inv.a[i] = stack;
					slot.c(null);
					return;
				}
			}
		} else {
			slot.c(null);
		}
	}
}
