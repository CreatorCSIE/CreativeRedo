package com.creativeredo.agent;

import java.util.List;

import org.lwjgl.opengl.GL11;

/**
 * 1231 重建选择盘（5F-0d 盘类实装批，2026-12-19）：c/m 壳族＝字段字母代移制
 * （mc=c/宽高=d,e/输入旗=g/字体=h，PROGRESS §2b 字母表 javap 对齐）；布局/交互常数
 * 同 PickerScreen0110 制式（b1.8 真源案卷 §9.5 回抄面）。1231 泵制差＝基类自带
 * handleInput（主类调 d()V），agent 屏挂 currentScreen 即被 native 泵喂绝对屏幕坐标，
 * 零新织入。编译路线＝stubs-5g 隔离树；运行期 Class.forName(l2NewScreen) 装载。
 * ESC 关屏随基类 a(CI)V 内建（可读源 keyTyped→displayGuiScreen(null)+setIngameFocus 实证）。
 */
public final class PickerScreen1231 extends net.minecraft.client.c.m {

	private static final int COLS = 9;
	private static final int CELL = 24;
	private final int[] ids;

	public PickerScreen1231() {
		this.g = true; // allowUserInput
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
		int gx0 = this.d / 2 - 108;
		int gy0 = this.e / 2 - 60;
		a(this.d / 2 - 120, 30, this.d / 2 + 120, 180, 0x90050500, 0xC0303060); // 面板渐变（实物常数同 0110）
		int hover = hit(mouseX, mouseY);
		if (hover >= 0) {
			int hx = gx0 + (hover % COLS) * CELL;
			int hy = gy0 + (hover / COLS) * CELL;
			a(hx - 3, hy - 8, hx + 23, hy + 18, 0x90FFFFFF, 0xC0FFFFFF); // hover 半透明白框（垫底）
		}
		a(this.h, "Select block", this.d / 2, 40, 0xFFFFFF);
		drawIcons(gx0, gy0, hover);
	}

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
			GL11.glBindTexture(3553, PickerHooks.terrainTex(this.c));
			beginLit();
			for (int k = 0; k < ids.length; k++) {
				Object blk = PickerHooks.blockById(ids[k]);
				if (blk == null) {
					continue;
				}
				int cx = gx0 + (k % COLS) * CELL;
				int cy = gy0 + (k / COLS) * CELL;
				GL11.glPushMatrix();
				GL11.glTranslatef(cx, cy, 0f);
				GL11.glScalef(10f, 10f, 10f);
				GL11.glTranslatef(1f, 0.5f, 8f);
				GL11.glRotatef(210f, 1f, 0f, 0f);
				GL11.glRotatef(45f, 0f, 1f, 0f);
				if (k == hover) {
					GL11.glScalef(1.6f, 1.6f, 1.6f);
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
			PickerHooks.pickBlock(this.c, ids[k]);
		}
	}

	/** 命中区同 0110：x∈[cx-3,cx+21]、y∈[cy-9,cy+15]；越界返回 -1。 */
	private int hit(int mx, int my) {
		int gx0 = this.d / 2 - 108;
		int gy0 = this.e / 2 - 60;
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
