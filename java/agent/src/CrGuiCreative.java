/**
 * b1.7.3 创造盘（Phase 3 spec §4，蓝本＝b1.8 GuiContainerCreative 逐项对表）：
 * extends 游戏 id——xSize/ySize=176/208；背景/滚动条＝agent jar 内置 b1.8 allitems.png
 * 切片 /gui/cr_creative.png（用户裁定 2026-12-13 资产豁免，AGENTS.md），加载失败回落
 * era-native 平涂面板（spec §7 风险 6 兜底条款）；滚轮＋滚动条拖拽分页（b1.8 同式，
 * 轨道 x=+155..169、y=+17..179）；点击全本地（直调容器 doClick，零 windowClick 包链；
 * 窗内空点不丢弃＝b1.7.3 形态保守，防滚条误丢，差异记 run-record）；关屏清 tmp＋
 * 光标归零＋openContainer 复位（不走基类 h() 的 windowClose/丢光标路径）。
 * 渲染基座白送：id.a(IIF)V 循环槽表画堆/悬停框/光标堆/tooltip（本窗 javap 法体实证）。
 * 渲染收尾回基线态（GL 泄漏纪律，Phase 2 v11 教训）：只加 glColor4f 复位＋绑定自有纹理。
 * 构造签名 (gs, Object)——Object＝Minecraft.p 渲染引擎（ContainerScreens 反射注入，
 * 绕开「命名包 stub 不可引用默认包类型」限制）。
 */
public final class CrGuiCreative extends id {

	private final ji engine;
	private final gs player;
	private float scroll;
	private boolean dragging;
	private boolean prevDown;
	private boolean b18Skin = true;

	public CrGuiCreative(gs player, Object engine) {
		super(new CrContainerCreative(player));
		this.player = player;
		this.engine = (ji) engine;
		this.a = 176;
		this.i = 208;
		this.f = true;
	}

	protected void a(float partial) {
		int left = (this.c - this.a) / 2;
		int top = (this.d - this.i) / 2;
		org.lwjgl.opengl.GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		if (this.b18Skin) {
			try {
				org.lwjgl.opengl.GL11.glBindTexture(3553, this.engine.b("/gui/cr_creative.png"));
				b(left, top, 0, 0, this.a, this.i);
				// 滑块随背景层绘制（b1.8 同位）——super.a() 尾段 tooltip/hover 的 GL 态会压暗后绘件。
				b(left + 154, top + 17 + (int) (145.0F * this.scroll), 0, 208, 16, 16);
				return;
			} catch (Throwable t) {
				this.b18Skin = false;
				System.out.println("[CreativeRedo] b1.8 skin FAILED, era-native fallback: " + t);
			}
		}
		a(left, top, left + this.a, top + this.i, 0xC0555555, 0xC02A2A3A);
	}

	protected void k() {
		// sj.b＝无阴影重载（sj.a 系 x+1/y+1 偏移阴影版，本窗 javap 实证）。
		this.g.b("Item selection", 8, 6, 4210752);
	}

	public void a(int mouseX, int mouseY, float partial) {
		int left = (this.c - this.a) / 2;
		int top = (this.d - this.i) / 2;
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
		if (this.dragging && ((CrContainerCreative) this.j).maxOffset() > 0) {
			float s = (mouseY - (y0 + 8)) / (y1 - y0 - 16.0F);
			this.scroll = clamp(s);
			((CrContainerCreative) this.j).fillPage(this.scroll);
		}
		super.a(mouseX, mouseY, partial);
	}

	protected void a(int mouseX, int mouseY, int button) {
		if (button != 0 && button != 1) {
			return;
		}
		gp slot = slotAt(mouseX, mouseY);
		int slotId;
		if (slot != null) {
			slotId = slot.a;
		} else if (!inside(mouseX, mouseY)) {
			slotId = -999;
		} else {
			return;
		}
		boolean shift = org.lwjgl.input.Keyboard.isKeyDown(42) || org.lwjgl.input.Keyboard.isKeyDown(54);
		this.j.a(slotId, button, shift, this.player);
	}

	public void f() {
		super.f();
		int wheel = org.lwjgl.input.Mouse.getEventDWheel();
		if (wheel != 0) {
			int m = ((CrContainerCreative) this.j).maxOffset();
			if (m == 0) {
				return; // 单页禁滚（勘正语义，b1.6.6 引擎 r07 同款）
			}
			this.scroll = clamp(this.scroll + (wheel > 0 ? -1.0F : 1.0F) / m);
			((CrContainerCreative) this.j).fillPage(this.scroll);
		}
	}

	public void h() {
		CrContainerCreative.TMP.clear();
		this.player.c.b(null);
		this.player.e = this.player.d;
	}

	private gp slotAt(int mouseX, int mouseY) {
		int lx = mouseX - (this.c - this.a) / 2;
		int ly = mouseY - (this.d - this.i) / 2;
		for (int k = 0; k < this.j.e.size(); k++) {
			gp slot = (gp) this.j.e.get(k);
			if (lx >= slot.b - 1 && lx < slot.b + 17 && ly >= slot.c - 1 && ly < slot.c + 17) {
				return slot;
			}
		}
		return null;
	}

	private boolean inside(int mouseX, int mouseY) {
		int lx = mouseX - (this.c - this.a) / 2;
		int ly = mouseY - (this.d - this.i) / 2;
		return lx >= 0 && ly >= 0 && lx < this.a && ly < this.i;
	}

	private static float clamp(float v) {
		if (v < 0.0F) {
			return 0.0F;
		}
		return v > 1.0F ? 1.0F : v;
	}
}
