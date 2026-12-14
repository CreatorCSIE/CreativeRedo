import com.creativeredo.agent.Anchor;
import com.creativeredo.agent.AnchorRegistry;

/**
 * a1.1.2 代创造盘（Phase 3 3C，design-3c.md B4-B10；r02 勘误重排）＝无包装 Container 代
 * （容器系自 indev 连续，用户裁定 2026-12-14；GUI 面无光标字段＝eu.e 直写）：extends 游戏 ee——
 * 布局＝纹理真容（8 列×9 行=72 创造槽 x=8+18c/y=18+18r＋快捷栏 9 y=184，无背包区，
 * 滑块轨道 x=151..167）；背景/滚动条＝b1.8 切片 typed ey 绑定（引擎由 ContainerScreens 按锚
 * renderEngineField Object 注入——命名包 stub 不可引用默认包类型，绕道 3B 先例），失败一次记
 * b18Skin=false 走 lm 渐变平涂；标题＝反射路（r10 用户裁定补：kd 撞名三雷——锚 fontField
 * ＋fontDrawMethod 懒读 bh.g 无阴影核心 a(String,IIIZ)）；光标＝eu.e public 直写（arg1 真件即 eu，基类 drawScreen 自画）；
 * 点击覆写＝创造槽 b1.8 无限语义（ev.e() copy；带光标＝忽略不可复写），其余槽交父类算法
 * 原样（A4 语义）；关屏 h()V 清 TMP＋光标归零不调 super（不丢物）。供给过滤＝ly.n[id]!=null &&
 * bc.a(ly.n[id].f())（ly=Block 勘误钉正）＋di.c[256..] 非空枚。
 * 默认包（AGENTS.md 织入 3；构建期 CrRelocate 改挂 com/creativeredo/agent）。
 */
public final class CrGuiAlpha extends ee {

	private static final CrInvAlpha TMP = new CrInvAlpha();

	private final gh inv;
	private final eu playerInv;
	private final ey engine;
	private final java.util.List items = new java.util.ArrayList();
	private final String versionKey;
	private java.lang.reflect.Field fontF;
	private java.lang.reflect.Method fontM;
	private boolean fontSearched;
	private boolean fontFailed;
	private float scroll;
	private boolean dragging;
	private boolean prevDown;
	private boolean b18Skin = true;

	public CrGuiAlpha(gh inventory, Object engine, String versionKey) {
		this.inv = inventory;
		this.playerInv = (eu) inventory;
		this.engine = (ey) engine;
		this.versionKey = versionKey;
		this.a = 176;
		this.h = 208;
		for (int i = 0; i < ly.n.length; i++) {
			if (ly.n[i] != null && bc.a(ly.n[i].f())) {
				items.add(new ev(ly.n[i], 1));
			}
		}
		for (int i = 256; i < di.c.length; i++) {
			if (di.c[i] != null) {
				items.add(new ev(di.c[i], 1));
			}
		}
		for (int row = 0; row < 9; row++) {
			for (int col = 0; col < 8; col++) {
				this.i.add(new mm(this, TMP, col + row * 8, 8 + col * 18, 18 + row * 18));
			}
		}
		for (int col = 0; col < 9; col++) {
			this.i.add(new mm(this, inv, col, 8 + col * 18, 184));
		}
		fillPage(0.0F);
	}

	protected void a(float partial) {
		int left = (this.c - this.a) / 2;
		int top = (this.d - this.h) / 2;
		org.lwjgl.opengl.GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		if (this.b18Skin) {
			try {
				org.lwjgl.opengl.GL11.glBindTexture(3553, this.engine.a("/gui/cr_creative.png"));
				b(left, top, 0, 0, this.a, this.h);
				// 滑块连续定位（行级制式，b1.8 GCC L159 同式）。
				b(left + 154, top + 17 + (int) (145.0F * this.scroll), 0, 208, 16, 16);
				drawTitle(left, top);
				return;
			} catch (Throwable t) {
				this.b18Skin = false;
				System.out.println("[CreativeRedo] b1.8 skin FAILED, era-native fallback: " + t);
			}
		}
		a(left, top, left + this.a, top + this.h, 0xC0555555, 0xC02A2A3A);
		drawTitle(left, top);
	}

	/** Item selection 标题（r10 用户裁定补）：字体件 kd 与 0630 kd=IInventory 撞名三雷——
	 *  反射路＝bh.g 字段（锚 fontField）懒读＋kd 核心 a(String,IIIZ)（锚 fontDrawMethod，
	 *  shadow=false＝无阴影，b1.7.3 sj.b 同语义；阴影版 a(String,III)＝x+1/y+1 双绘弃用）。
	 *  字体在 a(bh,II) 屏显期才赋值（r01 同形教训）——每帧懒读，null 即跳帧不缓存失败。 */
	private void drawTitle(int left, int top) {
		if (this.fontFailed) {
			return;
		}
		try {
			Anchor an = AnchorRegistry.byVersion(this.versionKey);
			if (an == null || an.l3FontField == null || an.l3FontDrawMethod == null) {
				return;
			}
			if (!this.fontSearched) {
				this.fontSearched = true;
				Class<?> c = getClass();
				while (c != null && this.fontF == null) {
					try {
						this.fontF = c.getDeclaredField(Anchor.fieldName(an.l3FontField));
					} catch (NoSuchFieldException e) {
						c = c.getSuperclass();
					}
				}
				if (this.fontF == null) {
					this.fontFailed = true;
					System.out.println("[CreativeRedo] alpha font field absent: " + an.l3FontField);
					return;
				}
				this.fontF.setAccessible(true);
			}
			Object font = this.fontF.get(this);
			if (font == null) {
				return;
			}
			if (this.fontM == null) {
				this.fontM = font.getClass().getMethod(Anchor.methodName(an.l3FontDrawMethod),
						String.class, Integer.TYPE, Integer.TYPE, Integer.TYPE);
			}
			// b(String,III)＝无阴影入口（字节码 `a(...,iconst_0)` 实证）且系 l10n FR 挂点位——
			// 直调核心 a(String,IIIZ) 会绕过翻译致标题与 b1.7.3 盘文字不一致（r10 用户裁定）。
			this.fontM.invoke(font, new Object[] {
					"Item selection", Integer.valueOf(left + 8), Integer.valueOf(top + 6),
					Integer.valueOf(4210752) });
		} catch (Throwable t) {
			this.fontFailed = true;
			System.out.println("[CreativeRedo] alpha title FAILED: " + t);
		}
	}

	public void a(int mouseX, int mouseY, float partial) {
		int left = (this.c - this.a) / 2;
		int top = (this.d - this.h) / 2;
		int x0 = left + 155;
		int y0 = top + 17;
		int x1 = x0 + 14;
		int y1 = y0 + 162;
		boolean down = org.lwjgl.input.Mouse.isButtonDown(0);
		if (!this.prevDown && down && mouseX >= x0 && mouseY >= y0 && mouseX < x1 && mouseY < y1) {
			this.dragging = true;
		}
		if (!down) {
			this.dragging = false;
		}
		this.prevDown = down;
		if (this.dragging && maxOffset() > 0) {
			this.scroll = clamp((mouseY - (y0 + 8)) / (y1 - y0 - 16.0F));
			fillPage(this.scroll);
		}
		super.a(mouseX, mouseY, partial);
	}

	protected void a(int mouseX, int mouseY, int button) {
		if (button != 0 && button != 1) {
			return;
		}
		int lx = mouseX - (this.c - this.a) / 2;
		int ly = mouseY - (this.d - this.h) / 2;
		mm slot = slotAt(lx, ly);
		if (slot != null && slot.b == TMP) {
			creativeClick(slot, button, isShift());
			return;
		}
		// 背包/快捷槽＋外区丢弃（bi.a(ev)V）＝父类算法原样（design-3c.md A4/B6）。
		super.a(mouseX, mouseY, button);
	}

	protected void b(int mouseX, int mouseY, int button) {
		int wheel = org.lwjgl.input.Mouse.getEventDWheel();
		if (wheel != 0) {
			int m = maxOffset();
			if (m == 0) {
				return; // 单页禁滚
			}
			this.scroll = clamp(this.scroll + (wheel > 0 ? -1.0F : 1.0F) / m);
			fillPage(this.scroll);
		}
	}

	public void h() {
		// 关屏（design-3c.md B7）：TMP 清＋光标归零，不调 super＝不丢光标物。
		TMP.clear();
		this.playerInv.e = null;
	}

	/** 创造槽＝b1.7.3 infiniteClick 完全同形（同 id 左＝+1/shift＝满堆/右＝-1；
	 *  不同 id 带光标＝删除；空光标＝copy）。槽内容永不改。r05 用户裁定对齐。 */
	private void creativeClick(mm slot, int button, boolean shift) {
		ev carried = this.playerInv.e;
		ev shown = slot.b();
		if (carried != null && shown != null && carried.c == shown.c) {
			int max = carried.c();
			if (button == 0) {
				if (shift) {
					carried.a = max;
				} else if (carried.a < max) {
					carried.a = carried.a + 1;
				}
			} else if (carried.a <= 1) {
				this.playerInv.e = null;
			} else {
				carried.a = carried.a - 1;
			}
			return;
		}
		if (carried != null) {
			this.playerInv.e = null;
			return;
		}
		if (shown != null) {
			ev copy = shown.e();
			if (shift) {
				copy.a = copy.c();
			}
			this.playerInv.e = copy;
		}
	}

	private int maxOffset() {
		// 勘正分页式（b1.8 行级语义，b1.6.6 引擎 r07 用户实证同款）：可滚行数
		// ＝ceil(size/8)-9；≤0＝单页禁滚。旧离散页制（ceil(size/72) 整页跳）弃用。
		int rows = (items.size() + 7) / 8;
		int m = rows - 9;
		return m < 0 ? 0 : m;
	}

	private void fillPage(float s) {
		int m = maxOffset();
		int off = m == 0 ? 0 : (int) (s * m + 0.5D);
		if (off < 0) {
			off = 0;
		}
		for (int row = 0; row < 9; row++) {
			for (int col = 0; col < 8; col++) {
				int idx = col + (row + off) * 8;
				TMP.a(col + row * 8, idx < items.size() ? (ev) items.get(idx) : null);
			}
		}
	}

	private mm slotAt(int lx, int ly) {
		for (int k = 0; k < this.i.size(); k++) {
			mm s = (mm) this.i.get(k);
			if (lx >= s.e - 1 && lx < s.e + 17 && ly >= s.f - 1 && ly < s.f + 17) {
				return s;
			}
		}
		return null;
	}

	private static boolean isShift() {
		return org.lwjgl.input.Keyboard.isKeyDown(42) || org.lwjgl.input.Keyboard.isKeyDown(54);
	}

	private static float clamp(float v) {
		if (v < 0.0F) {
			return 0.0F;
		}
		return v > 1.0F ? 1.0F : v;
	}
}
