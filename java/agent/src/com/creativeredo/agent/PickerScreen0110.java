package com.creativeredo.agent;

import java.util.List;

import org.lwjgl.opengl.GL11;

/**
 * 0110 重建选择盘（Phase 2 spec §4）：复刻 0.30-c Select-blocks 语义——
 * 布局逐参数抄原生 e/d.drawScreen（本窗 javap 全法体实证）：9 列×24px 网格
 * （原点 c/2-108, d/2-60）、面板渐变 (c/2-120,30)→(c/2+120,180) 0x90050500→0xC0303060
 * （v14 勘误：v6 抄录 0x90000000→0xC0000000 系误读——c0.30-c 实物 jar e/d.a(II)V 本窗 javap
 * ldc 实证 -1878719232/-1070583712＝黑→深蓝，底蓝通道 0x303060 即"蓝底渐变"来源，
 * 0.30 非混淆树同值互证；纯黑底实跑观感＝灰幕，r13 实拍证伪），
 * 标题 "Select block" 白字 (c/2-40,40)、hover 渐变框 (x-3,y-8)→(x+23,y+18) 0x90FFFFFF→0xC0FFFFFF
 * （v15 用户裁定：鲜蓝改回半透明白＝与实物语义一致；本窗 javap 实证原生 -1862270977/-1056964609）
 * ＋hover 图标 1.6 倍放大、命中区 x∈[cx-3,cx+21] y∈[cy-9,cy+15]。
 * 点击＝写 mainInventory[selected]＋关屏（原生 replaceSlot(k)+displayGui(null) 同语义）。
 * 图标渲染＝v7 用户裁定照抄 1223 GuiCreativeInventory（d/o）循环体：terrain.png 绑定＋
 * 格原点直移 translate(cx,cy)＋scale 10＋translate(1,0.5,8)＋rotX 210/rotY 45＋hover 1.6 倍
 * （1223 与 0.30 布局同构，图标角度 1223 即 210/45＝0110 RenderBlocks 在册配方；
 * 0.30-c 原生 -30/45＋负缩放系经典 TileTileConverter 坐标系，0110 渲染器不适用）。
 * 绘制序同 1223：面板→hover 框→标题→图标。混淆名全读锚表 rebuildRefs。
 * 编译路线＝java/agent/stubs 编译期 stub 直链（spec §7 裁定，stub 不入 jar）。
 * ESC 关屏随基类 a(CI)V 内建行为，不覆写 keyPressed。
 */
public final class PickerScreen0110 extends net.minecraft.client.b.g {

	private static final int COLS = 9;
	private static final int CELL = 24;
	private final int[] ids;

	public PickerScreen0110() {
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
		// v10 用户裁定：不叠全屏渐变（对齐 1223 观感＝亮世界＋面板，撤销 v9）。
		a(this.c / 2 - 120, 30, this.c / 2 + 120, 180, 0x90050500, 0xC0303060); // 面板渐变（v14 实物常数＝黑→深蓝，同 1223 观感）
		int hover = hit(mouseX, mouseY);
		// v13 勘误：hover 框关光直绘（原始 glColor 直通）。带光绘制时平面四边形法线 (0,0,1)
		// 正背对 rotX180 固化后的置光方向 (-0.4,-1,-1)＝漫反射 0，只剩环境光＝发灰（r12 实拍）。
		// 受光段只归图标立方体（beginLit/endLit 在 drawIcons 内，r12 已验明暗三面正确）。
		if (hover >= 0) {
			int hx = gx0 + (hover % COLS) * CELL;
			int hy = gy0 + (hover / COLS) * CELL;
			a(hx - 3, hy - 8, hx + 23, hy + 18, 0x90FFFFFF, 0xC0FFFFFF); // hover 渐变框（v15 实物常数＝半透明白，先画＝垫底）
		}
		// 原生调用＝(font, text, d/2, 40, 白)：0110 a(i,String,III)V 法体为居中绘制（x-width/2），
		// x 传屏幕中心（v8 勘误：前轮误读字节码把 y=40 当成了 x-40）。
		a(this.g, "Select block", this.c / 2, 40, 0xFFFFFF);
		drawIcons(gx0, gy0, hover);
	}

	/** 物品光照开段＝GuiInventory L48-51 逐句：rotX180 下置光（LIGHT0 方向随 MODELVIEW 固化）＋NORMALIZE。 */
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

	/** 关段＝NORMALIZE off＋disableStandardItemLighting（LIGHTING/LIGHT0/1/COLOR_MATERIAL 全关）——
	 *  v11 暗幕教训：收尾必须回 GuiIngame 每帧基线态，绝不裸 glEnable(LIGHTING)。 */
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
			beginLit(); // v12：图标受光（原生物品段同配方，立方体三面明暗＝1223 观感）
			for (int k = 0; k < ids.length; k++) {
				Object blk = PickerHooks.blockById(ids[k]);
				if (blk == null) {
					continue;
				}
				int cx = gx0 + (k % COLS) * CELL;
				int cy = gy0 + (k / COLS) * CELL;
				GL11.glPushMatrix();
				GL11.glTranslatef(cx, cy, 0f); // 1223 d/o 实证＝格原点直移（v7 用户裁定照抄 1223）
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

	/** 命中区抄原生 b(II)I：x∈[cx-3,cx+21]、y∈[cy-9,cy+15]；越界返回 -1。 */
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
