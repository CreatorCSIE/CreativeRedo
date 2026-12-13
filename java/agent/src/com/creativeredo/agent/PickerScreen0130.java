package com.creativeredo.agent;

import java.util.List;

import org.lwjgl.opengl.GL11;

/**
 * 0130 重建选择盘（design-0130 §4-7）：抄 PickerScreen0110——布局/常数/渲染序全同
 * （0.30 语义 Select-blocks：9 列×24px 网格、面板黑→深蓝渐变、半透明白 hover 框、
 * 1223 配方等轴图标＋受光段），仅名面换轨：基类＝0130 GuiScreen b/j（字体 b/l、
 * 渐变助手 a(IIIIII)V 沿超类 b/m 解析，JVMS 5.4.3.3）。
 * 入口＝主类 runTick 背包键分支 ENTRY 改写→ContainerScreens→PickerHooks.openPickerScreen
 * （0110 的控制器 RETARGET 现靶 0128 起灭失，design-0130 §2）。
 * 点击＝写 mainInventory[selected]＋关屏；ESC 关屏随基类 a(CI)V 内建行为，不覆写 keyPressed。
 * 混淆名全读锚表 rebuildRefs（PickerHooks 静态缓存按当前锚惰性建——两锚不同跑，复用安全）。
 * 编译路线＝java/agent/stubs 编译期 stub 直链（phase2 spec §7 裁定，stub 不入 jar）。
 */
public final class PickerScreen0130 extends net.minecraft.client.b.j {

	private static final int COLS = 9;
	private static final int CELL = 24;
	private final int[] ids;

	public PickerScreen0130() {
		this.f = true; // allowUserInput
		int[] loaded;
		try {
			List<Object> blocks = PickerHooks.supply();
			loaded = new int[blocks.size()];
			for (int k = 0; k < loaded.length; k++) {
				loaded[k] = PickerHooks.blockId(blocks.get(k));
			}
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] picker supply FAILED: " + t);
			loaded = new int[0];
		}
		ids = loaded;
	}

	@Override
	public void a(int mouseX, int mouseY) {
		if (ids.length == 0) {
			return;
		}
		int gx0 = this.c / 2 - 108;
		int gy0 = this.d / 2 - 60;
		a(this.c / 2 - 120, 30, this.c / 2 + 120, 180, 0x90050500, 0xC0303060); // 面板渐变（实物常数＝黑→深蓝，同 0110）
		int hover = hit(mouseX, mouseY);
		if (hover >= 0) {
			int hx = gx0 + (hover % COLS) * CELL;
			int hy = gy0 + (hover / COLS) * CELL;
			a(hx - 3, hy - 8, hx + 23, hy + 18, 0x90FFFFFF, 0xC0FFFFFF); // hover 渐变框（半透明白，先画＝垫底）
		}
		// 原生调用＝居中绘制（x 传屏幕中心，承 0110 v8 勘误口径）。
		a(this.g, "Select block", this.c / 2, 40, 0xFFFFFF);
		drawIcons(gx0, gy0, hover);
	}

	/** 物品光照开段＝GuiInventory 逐句：rotX180 下置光＋NORMALIZE（承 0110 r12 验明配方）。 */
	private void beginLit() {
		try {
			GL11.glPushMatrix();
			GL11.glRotatef(180f, 1f, 0f, 0f);
			PickerHooks.itemLighting(true);
			GL11.glPopMatrix();
			GL11.glEnable(2977); // NORMALIZE
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] picker light-on FAILED: " + t);
		}
	}

	/** 关段＝NORMALIZE off＋disableStandardItemLighting——收尾回 GuiIngame 每帧基线态（v11 暗幕教训）。 */
	private void endLit() {
		try {
			GL11.glDisable(2977); // NORMALIZE
			PickerHooks.itemLighting(false);
		} catch (Throwable ignored) {
		}
	}

	private void drawIcons(int gx0, int gy0, int hover) {
		try {
			final Object rb = PickerHooks.renderBlocks();
			GL11.glBindTexture(3553, PickerHooks.terrainTex(this.b));
			beginLit(); // 图标受光（立方体三面明暗＝1223 观感）
			for (int k = 0; k < ids.length; k++) {
				Object blk = PickerHooks.blockById(ids[k]);
				if (blk == null) {
					continue;
				}
				int cx = gx0 + (k % COLS) * CELL;
				int cy = gy0 + (k / COLS) * CELL;
				GL11.glPushMatrix();
				GL11.glTranslatef(cx, cy, 0f); // 格原点直移（v7 用户裁定照抄 1223）
				GL11.glScalef(10f, 10f, 10f);
				GL11.glTranslatef(1f, 0.5f, 8f);
				GL11.glRotatef(210f, 1f, 0f, 0f);
				GL11.glRotatef(45f, 0f, 1f, 0f);
				if (k == hover) {
					GL11.glScalef(1.6f, 1.6f, 1.6f); // 原生 hover 放大
				}
				GL11.glColor4f(1f, 1f, 1f, 1f);
				PickerHooks.drawBlock(rb, blk);
				GL11.glPopMatrix();
			}
			endLit();
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] picker icon FAILED: " + t);
		}
	}

	@Override
	protected void a(int mouseX, int mouseY, int button) {
		if (button != 0) {
			return;
		}
		int k = hit(mouseX, mouseY);
		if (k >= 0) {
			PickerHooks.pickBlock(this.b, ids[k]);
		}
	}

	/** 命中区抄原生：x∈[cx-3,cx+21]、y∈[cy-9,cy+15]；越界返回 -1。 */
	private int hit(int mx, int my) {
		int gx0 = this.c / 2 - 108;
		int gy0 = this.d / 2 - 60;
		for (int k = 0; k < ids.length; k++) {
			int cx = gx0 + (k % COLS) * CELL;
			int cy = gy0 + (k / COLS) * CELL;
			if (mx >= cx - 3 && mx <= cx + 21 && my >= cy - 9 && my <= cy + 15) {
				return k;
			}
		}
		return -1;
	}
}
