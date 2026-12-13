package com.creativeredo.agent;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.a.b;
import net.minecraft.a.c.i;
import net.minecraft.client.b.a.e;
import net.minecraft.client.b.a.h;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

/**
 * 0130 容器形创造盘（r7 批，design-0130c §1＋c1 勘正：贴 0630/a1.1.2/b1.7.3 Cr* 盘语义，
 * 蓝本＝CrGuiCreative/CrContainerCreative，非 picker 渐变高窗——用户指认「盲抄」勘正）。
 * 形制＝176×208 固定窗＋agent jar 内置 b1.8 切片 /gui/cr_creative.png 背景（AGENTS.md 资产
 * 豁免在册；加载失败回落 Cr* 同款平涂 0xC0555555→0xC02A2A3A）；供给区＝8 列×9 行=72 槽
 * @(8+18c,18+18r)＋热键栏 9@(8+18i,184)（Cr* 母本无主背包/甲袋段，同形）；标题
 * "Item selection"@(8,6) 色 4210752 无阴影（g.b 重载，原生 c() 同径）。
 * 分页＝滚动条轨道 x=+155..169、y=+17..179、滑块 b(left+154, top+17+145·scroll, 0,208,16,16)
 * ＋滚轮——0130 基类 a(II)V/a(III)V/a(CI)V 皆 final 且 b/j.f() 系鼠标事件泵（final），
 * 无绘制/点击钩可挂⇒轮询全落 a()V tick（原生 b/a/d 合成轮询实证其每帧调用；Cr* 轮询形制
 * 平移，差异记 run-record）。
 * 取给语义（r8 勘正批——c5 用户指认「一组不对」；承前『a()V 每帧』『f() 鼠标泵』两判翻正：
 * h.a()V＝关屏回写、鼠标泵＝b/j.e()、runTick 全局吞轮为热键栏滚动，皆本窗 javap 实物）：
 * CSLOT 织入把供给槽点击从基类终态机摘出（0130 态机无光标递增支，合并只『光标→槽』向＝
 * 基类不可弯出 +1），盘类 creativeClick 走 Cr* infiniteClick 同款＝空光标 copy 1/同 id
 * 左+1·右−1/shift 满堆/异 id 丢弃（光标＝反射直写 h.l——c6 实证 private，非承前所记 protected）；
 * 热键栏/窗外透传基类态机。
 * WHEEL 织入把 runTick 滚轮读点换装 stealWheel——盘在位⇒分页消费＋热键栏不动（b1.8 语义）。
 * 显示栈 count=1（贴母本）；SupplySlot.a()Z=false 双保险（CSLOT 已拦，基类放置/合并路仍死）。
 * 滚动条拖拽轮询迁 d()（每帧绘制入口 h.a(II)V→d() 钩，屏幕坐标；Mouse 瞬时态读取不经队列）。
 * 以下 r7 原文。取给语义（0130 终态机映射，b1.8 差异在册）：显示栈 count=64⇒左键整组
 * （count=stack.a）/右键单个（button==1→1）；SupplyInv.a(II) 无视请求恒发新栈＝无限；
 * SupplySlot.a()Z=false＝只取不放（b1.8 产出槽同款先例 b/a/c，本窗实证非 final）。
 * b1.8 差异：无 shift 支（0130 状态机不读修饰键）＋同 id 光标再点不递增（canTake=false
 * 拦合并）——皆基类 final 所限，取最贴语义。
 */
public final class CreativeContainer0130 extends h implements CreativeClickSink {

	private static final int COLS = 8;
	private static final int ROWS = 9;
	private static final int GRID = COLS * ROWS;

	private final List<Object> items = new ArrayList<Object>();
	private final SupplyInv shop = new SupplyInv();
	private float scroll;
	private boolean dragging;
	private boolean prevDown;
	private boolean b18Skin = true;

	public CreativeContainer0130(b inventory) {
		this.f = true; // allowUserInput（原生 b/a/d ctor 同形）
		try {
			List<Object> supply = PickerHooks.supply();
			for (int k = 0; k < supply.size(); k++) {
				Object blk = supply.get(k);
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
		for (int i = 0; i < 9; i++) {
			this.j.add(new e(this, inventory, i, 8 + i * 18, 184));
		}
	}

	@Override
	protected void d() {
		pollDrag(); // 每帧绘制入口（h.a(II)V→d()，屏幕坐标；r8 勘正：a()V 系关屏回写非 tick）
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
	protected void c() {
		this.g.b("Item selection", 8, 6, 4210752);
	}

	/** 滚动条拖拽轮询（Cr* 形制平移，钩位勘正＝d() 每帧而非 a()V）：Mouse 瞬时态读取，不经事件队列。 */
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

	/** carried 反射面（r6 勘正：h.l 实物 **private**，本窗 javap 字段区钉死——直写炸
	 *  IllegalAccessError＝c6 日志实证）。按类型定位免锚表加名：h 声明字段中唯一非 static
	 *  的 ItemStack 型即 carried（k=static 渲染器/a、i=I/j=List）。 */
	private static volatile Field carried;

	private static Field carriedField(Object gui) throws Exception {
		Field f = carried;
		if (f != null) {
			return f;
		}
		Class<?> cls = gui.getClass().getSuperclass(); // ＝运行期真身 GuiContainer
		for (Field d : cls.getDeclaredFields()) {
			if (!java.lang.reflect.Modifier.isStatic(d.getModifiers())
					&& d.getType() == i.class) {
				d.setAccessible(true);
				carried = d;
				return d;
			}
		}
		throw new NoSuchFieldException("carried (i-typed field in " + cls.getName() + ")");
	}

	private i getCarried() throws Exception {
		return (i) carriedField(this).get(this);
	}

	private void setCarried(i v) throws Exception {
		carriedField(this).set(this, v);
	}

	/** CSLOT 仲裁（Cr* infiniteClick 同式，光标＝反射直写 private l）：仅供给槽命中接管；
	 *  上限取 shop.c()=64（0130 供给全方块，堆叠上限齐 64，免 i.a()Lh 反射面——差异在册）。
	 *  反射失败返 false 透传基类（canTake=false 兜底＝无操作，安全）。 */
	public boolean creativeClick(int x, int y, int button) {
		SupplySlot hit = null;
		for (int k = 0; k < this.j.size(); k++) {
			Object s = this.j.get(k);
			if (s instanceof SupplySlot && ((e) s).a(x, y)) {
				hit = (SupplySlot) s;
				break;
			}
		}
		if (hit == null) {
			return false;
		}
		try {
			i cursor = getCarried();
			i shown = shop.a(hit.a); // 每点新栈（count=1），空页格＝null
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
	 *  单页（供给表装得下 72 槽）＝滚轮不动作——0223 r02 实跑勘正通病回修（用户口令
	 *  2026-12-13）：旧 pageCount=size/8-9+1 钳 1 制⇒轮一格 scroll 0↔1 跳满轨＋
	 *  物品粒度偏移吞首行（＝0223「两个滑动点/石头消失」同源缺陷）。 */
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

		public i a(int slot) {
			// 显示栈 count=1（r8 贴母本；CSLOT 已摘供给点击，基类拾取路仅剩透传兜底）。
			Object blk = blockAt(slot);
			return blk == null ? null : new i((net.minecraft.a.a.a.r) blk, 1);
		}

		public i a(int slot, int count) {
			// 无限取给：无视请求数恒发新栈。
			Object blk = blockAt(slot);
			return blk == null ? null : new i((net.minecraft.a.a.a.r) blk, count);
		}

		public void a(int slot, i stack) {
			// 供给不可写（放置/合并路已被 SupplySlot.a()Z=false 拦下，此为双保险）。
		}

		public String b() {
			return "Creative";
		}

		public int c() {
			return 64;
		}

		private Object blockAt(int slot) {
			// 行级页偏移（蓝本 col+(row+off)*8 ＝ slot+off*COLS 同式，0223 r02 勘正回修）。
			int idx = slot + offset * COLS;
			return idx >= 0 && idx < items.size() ? items.get(idx) : null;
		}
	}

	/** 供给槽：canTake=false＝禁放置/禁合并、只可取（原生 b/a/c 产出槽先例）。 */
	private static final class SupplySlot extends e {

		SupplySlot(h gui, b inv, int slot, int x, int y) {
			super(gui, inv, slot, x, y);
		}

		@Override
		public boolean a() {
			return false;
		}
	}
}
