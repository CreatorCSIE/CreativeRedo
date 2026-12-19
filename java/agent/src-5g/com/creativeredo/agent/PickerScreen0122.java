package com.creativeredo.agent;

import java.util.List;

import org.lwjgl.opengl.GL11;

/**
 * 0122/0124-1 重建选择盘（5F-0d 盘类实装批，2026-12-19）：b/i 壳族＝与 b/g（PickerScreen0110）
 * 字母全同制（mc=b/宽高=c,d/输入旗=f/字体=g＝本文件逐行同 0110 形，仅基座换 b/i）——
 * PROGRESS §2b 三代字母表实证「结构全同形、字母表代移」。布局/交互常数回 b1.8 真源案卷
 * §9.5 同 0110 制式（9 列×24px、面板渐变、hover 半透明白框、图标 210/45 受光立方体）。
 * 混淆名全读锚表 rebuildRefs（PickerHooks 反射面，与壳族解耦）。
 * 编译路线＝stubs-5g 隔离树（b/i 撞 0110 字体 FQCN，stubs-0223 先例同制）；stub 不入 jar；
 * 运行期 Class.forName(l2NewScreen) 装载（doOpen 反射制式）。
 * ESC 关屏随基类 a(CI)V 内建行为（本窗字节码 d.a(null)V+b()V 同形实证）。
 */
public final class PickerScreen0122 extends net.minecraft.client.b.i {

	private static final int COLS = 9;
	private static final int CELL = 24;
	private final int[] ids;

	public PickerScreen0122() {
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
		a(this.c / 2 - 120, 30, this.c / 2 + 120, 180, 0x90050500, 0xC0303060); // 面板渐变（实物常数同 0110）
		int hover = hit(mouseX, mouseY);
		if (hover >= 0) {
			int hx = gx0 + (hover % COLS) * CELL;
			int hy = gy0 + (hover / COLS) * CELL;
			a(hx - 3, hy - 8, hx + 23, hy + 18, 0x90FFFFFF, 0xC0FFFFFF); // hover 半透明白框（垫底）
		}
		a(this.g, "Select block", this.c / 2, 40, 0xFFFFFF);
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
			GL11.glBindTexture(3553, PickerHooks.terrainTex(this.b));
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
			PickerHooks.pickBlock(this.b, ids[k]);
		}
	}

	/** 命中区同 0110：x∈[cx-3,cx+21]、y∈[cy-9,cy+15]；越界返回 -1。 */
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
