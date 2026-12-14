import com.creativeredo.agent.Anchor;
import com.creativeredo.agent.AnchorRegistry;

/**
 * 0630 代创造盘（Phase 3 3C，design-3c.md B4-B10；r02 勘误重排）＝无包装 Container 代：
 * hj 槽表直绑 IInventory，容器系自 indev 连续（用户裁定 2026-12-14，旧「无 Container 代」误名清退）；extends 游戏 hj——
 * 纹理像素实测＝**8 列×9 行=72 创造槽（x=8+18c/y=18+18r）＋快捷栏 9（y=184），无背包区**
 * （上窗「9×5+背包 y=121」布局笔记作废＝图标错位根因）；滑块轨道 x=151..167、y=18..177。
 * 背景/滚动条＝agent jar 内置 b1.8 切片 /gui/cr_creative.png（引擎 ContainerScreens 按锚注入
 * ＋反射 a/b 绑定，失败一次记 b18Skin=false 走 fx 渐变平涂）；标题＝fx.b(ej, "Item selection")
 * （r02 用户裁定补，0630 ej 无撞名 typed 直画）；光标＝hj.l private 反射 Field 读写
 * （基类 drawScreen 自画）；点击覆写＝创造槽 b1.8 无限语义（空光标左=整堆/右=1、
 * shift=满堆复制入背包、**带光标再点创造槽＝忽略不可复写**），快捷槽＋外区丢弃＝父类算法
 * 原样（A3 语义）；关屏清 TMP＋光标归零不调 super（不丢物）。
 * Block 表 gs＋纹理件 id 撞名三雷全走反射（design-3c.md B4）。
 * 默认包（继承游戏混淆类所需，AGENTS.md 织入 3；构建期 CrRelocate 改挂 com/creativeredo/agent）。
 */
public final class CrGuiInfdev extends hj {

	private static final CrInvInfdev TMP = new CrInvInfdev();

	private final kd inv;
	private final java.util.List items = new java.util.ArrayList();
	private java.lang.reflect.Field carried;
	private Object engine;
	private java.lang.reflect.Method engineGet;
	private java.lang.reflect.Method engineBind;
	private float scroll;
	private boolean dragging;
	private boolean prevDown;
	private boolean b18Skin = true;

	public CrGuiInfdev(kd inventory, Object engine, String versionKey) throws Exception {
		this.inv = inventory;
		this.a = 176;
		this.h = 208;
		Anchor an = AnchorRegistry.byVersion(versionKey);
		this.carried = hj.class.getDeclaredField(Anchor.fieldName(an.l3CarriedStackField));
		this.carried.setAccessible(true);
		// 引擎＝ContainerScreens 按锚 renderEngineField 反射注入（r01 勘误：ctor 期 dc.b 未设——
		// mc 系 displayGuiScreen 后 a(aw,II) 才回填，this.b.n 直读必 NPE）。id 撞名三雷：方法面
		// getClass() 反射缓存（design-3c.md B4）。
		this.engine = engine;
		Class<?> ec = this.engine.getClass();
		this.engineGet = ec.getMethod("a", String.class);
		this.engineBind = ec.getMethod("b", Integer.TYPE);
		buildSupply(an);
		for (int row = 0; row < 9; row++) {
			for (int col = 0; col < 8; col++) {
				this.j.add(new gq(this, TMP, col + row * 8, 8 + col * 18, 18 + row * 18));
			}
		}
		for (int col = 0; col < 9; col++) {
			this.j.add(new gq(this, inv, col, 8 + col * 18, 184));
		}
		fillPage(0.0F);
	}

	/** 供给表（design-3c.md A2）：方块＝gs.n[id]!=null && gs.n[id].a()==0（反射，
	 *  a()!=0＝不可获得/隐藏方块——2D 路 ge.c[id]=null→NPE，时代口径移 Phase 5）；
	 *  物品＝ge.c[256..] 非空枚（[0..255] 恒 null＝Item ctor 注册 c[256+id] 实证）。 */
	private void buildSupply(Anchor an) throws Exception {
		ClassLoader loader = hj.class.getClassLoader();
		String sb = an.l3SupplyBlockField;
		String owner = sb.substring(0, sb.indexOf('.'));
		String fname = sb.substring(sb.indexOf('.') + 1, sb.indexOf(':'));
		Class<?> blockCls = Class.forName(owner, false, loader);
		java.lang.reflect.Field bf = blockCls.getDeclaredField(fname);
		bf.setAccessible(true);
		Object barr = bf.get(null);
		java.lang.reflect.Method mat = blockCls.getMethod("a");
		int len = java.lang.reflect.Array.getLength(barr);
		for (int i = 0; i < len; i++) {
			Object blk = java.lang.reflect.Array.get(barr, i);
			if (blk != null && ((Integer) mat.invoke(blk)).intValue() == 0) {
				items.add(new hw((gs) blk, 1));
			}
		}
		for (int i = 256; i < ge.c.length; i++) {
			if (ge.c[i] != null) {
				items.add(new hw(ge.c[i], 1));
			}
		}
	}

	protected void a(float partial) {
		int left = (this.c - this.a) / 2;
		int top = (this.d - this.h) / 2;
		org.lwjgl.opengl.GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		if (this.b18Skin) {
			try {
				Object tex = this.engineGet.invoke(this.engine, "/gui/cr_creative.png");
				this.engineBind.invoke(this.engine, tex);
				b(left, top, 0, 0, this.a, this.h);
				// 滑块连续定位（行级制式，b1.8 GCC L159 同式；旧页量化弃用）。
				b(left + 154, top + 17 + (int) (145.0F * this.scroll), 0, 208, 16, 16);
				// 标题（r02 用户裁定补；r04 勘误＝ej.b＝a(…,false) 无阴影核心，
				// ej.a(String,III) 系 x+1/y+1 阴影版字节码实证——b1.7.3 sj.b 同语义）。
				this.g.b("Item selection", left + 8, top + 6, 4210752);
				return;
			} catch (Throwable t) {
				this.b18Skin = false;
				System.out.println("[CreativeRedo] b1.8 skin FAILED, era-native fallback: " + t);
			}
		}
		a(left, top, left + this.a, top + this.h, 0xC0555555, 0xC02A2A3A);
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
		gq slot = slotAt(lx, ly);
		if (slot != null && slot.f == TMP) {
			creativeClick(slot, button, isShift());
			return;
		}
		// 背包/快捷槽＋外区丢弃＝父类算法原样（design-3c.md A3/B6；窗内空点父类本就不丢）。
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

	public void a() {
		// 关屏（design-3c.md B7）：TMP 清＋光标归零，不调 super＝不丢光标物。
		TMP.clear();
		setCarried(null);
	}

	/** 创造槽＝b1.7.3 CrContainerCreative.infiniteClick 完全同形（b1.8 func_35309_a 同谱）：
	 *  同 id 左＝+1（shift＝满堆）/右＝-1（≤1 清光标）；不同 id 带光标＝光标删除；
	 *  空光标＝copy 堆（shift＝满堆）。槽内容永不改。r05 用户裁定对齐。 */
	private void creativeClick(gq slot, int button, boolean shift) {
		hw carried = carried();
		hw shown = slot.c();
		if (carried != null && shown != null && carried.c == shown.c) {
			int max = carried.c();
			if (button == 0) {
				if (shift) {
					carried.a = max;
				} else if (carried.a < max) {
					carried.a = carried.a + 1;
				}
			} else if (carried.a <= 1) {
				setCarried(null);
			} else {
				carried.a = carried.a - 1;
			}
			return;
		}
		if (carried != null) {
			setCarried(null);
			return;
		}
		if (shown != null) {
			hw copy = new hw(shown.c, shown.a, shown.d);
			if (shift) {
				copy.a = copy.c();
			}
			setCarried(copy);
		}
	}

	private int maxOffset() {
		// 勘正分页式（b1.8 行级语义，b1.6.6 引擎 r07 用户实证同款）：可滚行数
		// ＝ceil(size/8)-9；≤0＝单页禁滚。旧离散页制弃用（用户裁定 2026-12-14）。
		int rows = (items.size() + 7) / 8;
		int m = rows - 9;
		return m < 0 ? 0 : m;
	}

	/** 行级页偏移（CC L74 同式：idx=col+(row+off)·8）。 */
	private void fillPage(float s) {
		int m = maxOffset();
		int off = m == 0 ? 0 : (int) (s * m + 0.5D);
		if (off < 0) {
			off = 0;
		}
		for (int row = 0; row < 9; row++) {
			for (int col = 0; col < 8; col++) {
				int idx = col + (row + off) * 8;
				TMP.a(col + row * 8, idx < items.size() ? (hw) items.get(idx) : null);
			}
		}
	}

	private gq slotAt(int lx, int ly) {
		for (int k = 0; k < this.j.size(); k++) {
			gq s = (gq) this.j.get(k);
			if (lx >= s.d - 1 && lx < s.d + 17 && ly >= s.e - 1 && ly < s.e + 17) {
				return s;
			}
		}
		return null;
	}

	private hw carried() {
		try {
			return (hw) this.carried.get(this);
		} catch (IllegalAccessException e) {
			return null;
		}
	}

	private void setCarried(hw stack) {
		try {
			this.carried.set(this, stack);
		} catch (IllegalAccessException e) {
			System.out.println("[CreativeRedo] carried set FAILED: " + e);
		}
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
