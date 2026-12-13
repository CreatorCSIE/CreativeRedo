package com.creativeredo.agent;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.a.b;
import net.minecraft.a.bx.k;
import net.minecraft.client.c.a.g;
import net.minecraft.client.c.a.j;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

/**
 * 0223 容器形创造盘（4A-2 批，承 0130 r7/r8 收口制式＝贴 0630/a1.1.2/b1.7.3 Cr* 盘语义，
 * 蓝本＝CrGuiCreative/CrContainerCreative）。形制＝176×208 固定窗＋agent jar 内置 b1.8 切片
 * /gui/cr_creative.png 背景（AGENTS.md 资产豁免在册；加载失败回落平涂 0xC0555555→0xC02A2A3A）；
 * 供给区＝8 列×9 行=72 槽 @(8+18c,18+18r)＋热键栏 9 @(8+18i,184)；标题 "Item selection"@(8,6)
 * 色 4210752 无阴影（c/j.b 重载）。
 * 0223 代际形差（本窗 javap 实证，vs 0130）：GuiScreen=c/i extends c/k（0130=b/j extends b/m）、
 * GuiContainer=c/a/j（0130=b/a/h）、Slot=c/a/g（0130=b/a/e）、ItemStack=a/b/k（0130=a/c/i）、
 * Block=a/a/b/x（0130=a/a/a/r）——字母全异⇒独立桩树＋独立编译路（stubs-0223/src-0223，
 * IInventory a/b 同名异栈型＝主桩树不可合并，build.ps1 二批）。钩位＝d() 背景抽象钩
 * （a(IIF)V@30）＋e_() 前景层钩（a(IIF)V@432＝0130 h.c 同位异名）；drawScreen 带 partialTicks
 * （a(IIF)V，0130 a(II)V 异形——本盘不覆写）。轮询全落 d()（每帧绘制入口，屏幕坐标；
 * Mouse 瞬时态读取不经队列，承 0130 r8 勘正）。
 * 取给语义（承 0130 r8）：CSLOT 织入把供给槽点击从基类态机摘出（c/a/j.a(III)V＝protected
 * final，本窗实证；态机 canTake 双闸 @209/@308＝g.a(La/b/k;)Z 形参代），盘类 creativeClick
 * 走 Cr* infiniteClick 同款＝空光标 copy 1/同 id 左+1·右−1/shift 满堆/异 id 丢弃（光标＝反射
 * 直写 c/a/j.l——本窗 javap 字段区实证 private，与 0130 r6 勘正同形）；热键栏/窗外透传基类态机。
 * WHEEL 织入把 runTick 滚轮读点换装 stealWheel——盘在位⇒分页消费＋热键栏不动（b1.8 语义）。
 * 显示栈 count=1（贴母本）；SupplySlot.a(k)Z=false 双保险（CSLOT 已拦，基类放置/合并路仍死；
 * 拾取支不查 canTake＝g.a(II) 直读 inv，同 0130 态机形）。
 */
public final class CreativeContainer0223 extends j implements CreativeClickSink {

	private static final int COLS = 8;
	private static final int ROWS = 9;
	private static final int GRID = COLS * ROWS;

	private final List<Object> items = new ArrayList<Object>();
	private final SupplyInv shop = new SupplyInv();
	private float scroll;
	private boolean dragging;
	private boolean prevDown;
	private boolean b18Skin = true;

	public CreativeContainer0223(b inventory) {
		this.f = true; // allowUserInput（原生 c/a/f ctor 同形）
		try {
			List<Object> supply = PickerHooks.supply();
			for (int k0 = 0; k0 < supply.size(); k0++) {
				Object blk = supply.get(k0);
				if (blk != null) {
					items.add(blk);
				}
			}
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] container supply FAILED: " + t);
		}
		this.a = 176;
		this.i = 208;
		for (int row = 0; row < ROWS; row++) {
			for (int col = 0; col < COLS; col++) {
				this.j.add(new SupplySlot(this, shop, col + row * COLS,
						8 + col * 18, 18 + row * 18));
			}
		}
		for (int i0 = 0; i0 < 9; i0++) {
			this.j.add(new g(this, inventory, i0, 8 + i0 * 18, 184));
		}
	}

	@Override
	protected void d() {
		pollDrag(); // 每帧绘制入口（a(IIF)V→d()@30，屏幕坐标）
		int left = (this.c - this.a) / 2;
		int top = (this.d - this.i) / 2;
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		if (this.b18Skin) {
			try {
				GL11.glBindTexture(3553, PickerHooks.texture(this.b, "/gui/cr_creative.png"));
				b(left, top, 0, 0, this.a, this.i);
				// 滑块随背景层绘制（b1.8 同位，Cr* 尾段 GL 态压暗后绘件教训）。
				b(left + 154, top + 17 + (int) (145.0F * this.scroll), 0, 208, 16, 16);
				return;
			} catch (Throwable t) {
				this.b18Skin = false;
				System.out.println("[CreativeRedo] b1.8 skin FAILED, era-native fallback: " + t);
			}
		}
		a(left, top, left + this.a, top + this.i, 0xC0555555, 0xC02A2A3A);
	}

	@Override
	protected void e_() {
		this.g.b("Item selection", 8, 6, 4210752);
	}

	/** 滚动条拖拽轮询（Cr* 形制平移，承 0130 钩位＝d() 每帧）：Mouse 瞬时态读取，不经事件队列。 */
	private void pollDrag() {
		int mx = Mouse.getX() * this.c / this.b.b;
		int my = this.d - Mouse.getY() * this.d / this.b.c - 1;
		int x0 = (this.c - this.a) / 2 + 155;
		int y0 = (this.d - this.i) / 2 + 17;
		boolean down = Mouse.isButtonDown(0);
		if (!this.prevDown && down && mx >= x0 && my >= y0 && mx < x0 + 14 && my < y0 + 162) {
			this.dragging = true;
		}
		if (!down) {
			this.dragging = false;
		}
		this.prevDown = down;
		if (this.dragging && maxOffset() > 0) {
			this.scroll = clamp((my - (y0 + 8)) / (162.0F - 16.0F));
			this.shop.offset = pageOffset();
		}
	}

	/** carried 反射面（本窗 javap：c/a/j.l＝private，与 0130 h.l 同形——直写炸
	 *  IllegalAccessError）。按类型定位免锚表加名：c/a/j 声明字段中唯一非 static 的
	 *  ItemStack 型即 carried（k=static 渲染器/a、i/j=I/List）。 */
	private static volatile Field carried;

	private static Field carriedField(Object gui) throws Exception {
		Field f = carried;
		if (f != null) {
			return f;
		}
		Class<?> cls = gui.getClass().getSuperclass(); // ＝运行期真身 GuiContainer
		for (Field d : cls.getDeclaredFields()) {
			if (!java.lang.reflect.Modifier.isStatic(d.getModifiers())
					&& d.getType() == k.class) {
				d.setAccessible(true);
				carried = d;
				return d;
			}
		}
		throw new NoSuchFieldException("carried (k-typed field in " + cls.getName() + ")");
	}

	private k getCarried() throws Exception {
		return (k) carriedField(this).get(this);
	}

	private void setCarried(k v) throws Exception {
		carriedField(this).set(this, v);
	}

	/** CSLOT 仲裁（Cr* infiniteClick 同式，光标＝反射直写 private l）：仅供给槽命中接管；
	 *  上限取 shop.c()=64（0223 供给全方块，堆叠上限齐 64，免 k.a() 反射面——差异在册）。
	 *  反射失败返 false 透传基类（canTake=false 兜底＝无操作，安全）。 */
	public boolean creativeClick(int x, int y, int button) {
		SupplySlot hit = null;
		for (int s0 = 0; s0 < this.j.size(); s0++) {
			Object s = this.j.get(s0);
			if (s instanceof SupplySlot && ((g) s).a(x, y)) {
				hit = (SupplySlot) s;
				break;
			}
		}
		if (hit == null) {
			return false;
		}
		try {
			k cursor = getCarried();
			k shown = shop.a(hit.a); // 每点新栈（count=1），空页格＝null
			boolean shift = Keyboard.isKeyDown(42) || Keyboard.isKeyDown(45);
			if (cursor != null && shown != null && cursor.c == shown.c) {
				int max = shop.c();
				if (button == 0) {
					if (shift) {
						cursor.a = max;
					} else if (cursor.a < max) {
						cursor.a = cursor.a + 1;
					}
				} else if (cursor.a <= 1) {
					setCarried(null);
				} else {
					cursor.a = cursor.a - 1;
				}
			} else if (cursor != null) {
				setCarried(null); // 异 id：光标物丢弃（b1.8 创造盘语义）
			} else if (shown != null) {
				if (shift) {
					shown.a = shop.c();
				}
				setCarried(shown);
			}
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] creativeClick FAILED: " + t);
			return false;
		}
		return true;
	}

	/** WHEEL 转交（stealWheel 已判 sink）：每格＝一行（maxOffset 等分）。
	 *  单页（供给表 ≤72 槽装得下，0223 实测 l.a≈59）＝滚轮不动作——
	 *  r02 实跑勘正：旧 pageCount=size/8-9+1 钳 1 制⇒轮一格 scroll 0↔1 跳满轨＋
	 *  物品粒度偏移吞首行（用户截图「两个滑动点/石头消失」）。 */
	public void creativeWheel(int wheel) {
		if (maxOffset() == 0) {
			return;
		}
		this.scroll = clamp(this.scroll + (wheel > 0 ? -1.0F : 1.0F) / maxOffset());
		this.shop.offset = pageOffset();
	}

	/** 可滚行数（蓝本 fillPage 行级语义等价式）：ceil(size/COLS)-ROWS，≤0＝单页。 */
	private int maxOffset() {
		int rows = (items.size() + COLS - 1) / COLS;
		int m = rows - ROWS;
		return m < 0 ? 0 : m;
	}

	private int pageOffset() {
		int off = (int) (this.scroll * maxOffset() + 0.5D);
		return off < 0 ? 0 : off;
	}

	private static float clamp(float v) {
		if (v < 0.0F) {
			return 0.0F;
		}
		return v > 1.0F ? 1.0F : v;
	}

	/** 创造供给库存（动态页偏移版 fillPage——基类每帧 inv.a(slot) 直读，免 TMP 重填）。 */
	private final class SupplyInv implements b {

		int offset;

		public int a() {
			return GRID;
		}

		public k a(int slot) {
			// 显示栈 count=1（贴母本；CSLOT 已摘供给点击，基类拾取路仅剩透传兜底）。
			Object blk = blockAt(slot);
			return blk == null ? null : new k((net.minecraft.a.a.b.x) blk, 1);
		}

		public k a(int slot, int count) {
			// 无限取给：无视请求数恒发新栈。
			Object blk = blockAt(slot);
			return blk == null ? null : new k((net.minecraft.a.a.b.x) blk, count);
		}

		public void a(int slot, k stack) {
			// 供给不可写（放置/合并路已被 SupplySlot.a(k)Z=false 拦下，此为双保险）。
		}

		public String b() {
			return "Creative";
		}

		public int c() {
			return 64;
		}

		private Object blockAt(int slot) {
			// 行级页偏移（蓝本 col+(row+off)*8 ＝ slot+off*COLS 同式，r02 勘正）。
			int idx = slot + offset * COLS;
			return idx >= 0 && idx < items.size() ? items.get(idx) : null;
		}
	}

	/** 供给槽：canTake=false＝禁放置/禁合并、只可取（0223 代形参面 a(La/b/k;)Z，
	 *  原生产出槽先例制式）。 */
	private static final class SupplySlot extends g {

		SupplySlot(j gui, b inv, int slot, int x, int y) {
			super(gui, inv, slot, x, y);
		}

		@Override
		public boolean a(k stack) {
			return false;
		}
	}
}
