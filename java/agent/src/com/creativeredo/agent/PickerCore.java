package com.creativeredo.agent;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.lwjgl.opengl.GL11;

/**
 * picker 代选块屏引擎（5H，design-picker-engine §2）：四叶手盘（PickerScreen0110/0122/1231）
 * 共同语义收敛——本类零混淆名编译依赖，接入形状全读锚表 pickerRefs＋rebuildRefs（PickerHooks
 * 反射面复用），运行期薄壳（ShellFactory.genPickerShell）extends pickerBase 覆写 draw/click
 * 转发本类静态。语义常数＝本代真源（案卷 §1 普查表关账形，AGENTS.md 盘严格语义一致——
 * 勿与 container 代字面互抄）。任何异常只打日志，绝不炸游戏（Phase 0 冒烟纪律）。
 */
public final class PickerCore {

	// ---- 语义常数（四叶逐行同形＝本代关账形；代差出现再表化） ----

	private static final int COLS = 9;
	private static final int CELL = 24;
	private static final int OX = -108; // 网格原点 (w/2+OX, h/2+OY)
	private static final int OY = -60;
	private static final int PANEL_HALF = 120;
	private static final int PANEL_TOP = 30;
	private static final int PANEL_BOT = 180;
	private static final int PANEL_C1 = 0x90050500;
	private static final int PANEL_C2 = 0xC0303060;
	private static final int HOVER_X1 = -3;
	private static final int HOVER_Y1 = -8;
	private static final int HOVER_X2 = 23;
	private static final int HOVER_Y2 = 18;
	private static final int HOVER_C1 = 0x90FFFFFF;
	private static final int HOVER_C2 = 0xC0FFFFFF;
	private static final String TITLE = "Select block"; // picker 代字面（container 代＝"Item selection"，禁互抄）
	private static final int TITLE_Y = 40;
	private static final int TITLE_COLOR = 0xFFFFFF;
	private static final int HIT_X1 = -3;
	private static final int HIT_X2 = 21;
	private static final int HIT_Y1 = -9;
	private static final int HIT_Y2 = 15;

	/** 锚面缓存（versionKey → 字段/法反射件，同容器 Resolved 制）。 */
	static final class Resolved {
		Field width;
		Field height;
		Field mc;
		Field font;
		Method rect; // static (x1,y1,x2,y2,c1,c2)V——声明宿主＝基座父链（pickerRefs.rectHook）
		Method text; // static (font,String,x,y,color)V——基座 drawString 居中制（x-width/2）
	}

	static final class State {
		Resolved r;
		int[] ids;
	}

	private static final Map<String, Resolved> RES = new ConcurrentHashMap<String, Resolved>();
	private static final Map<Object, State> SCREENS = Collections
			.synchronizedMap(new IdentityHashMap<Object, State>());

	private PickerCore() {
	}

	/** 薄壳 ctor 转发面：解析锚面（版本缓存）＋置 allowUserInput＋读供源 id 表。
	 *  失败静默（ids 空＝draw 早退＝保守空盘，不炸游戏）。 */
	public static void init(Object screen, String versionKey) {
		try {
			Anchor a = AnchorRegistry.byVersion(versionKey);
			if (a == null || a.l2PickerRefs == null) {
				return;
			}
			State s = new State();
			s.r = resolved(versionKey, a, screen.getClass());
			s.ids = loadIds(a);
			String flag = Anchor.fieldName((String) a.l2PickerRefs.get("inputFlag"));
			fieldOf(screen.getClass(), flag).setBoolean(screen, true);
			SCREENS.put(screen, s);
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] picker core init FAILED " + versionKey + ": " + t);
		}
	}

	/** 薄壳 drawHook 转发面（＝叶 a(int,int) 逐句等价：面板→hover 框→标题→图标）。 */
	public static void onDraw(Object screen, int mouseX, int mouseY) {
		State s = SCREENS.get(screen);
		if (s == null || s.ids.length == 0) {
			return;
		}
		try {
			Resolved r = s.r;
			int w = r.width.getInt(screen);
			int h = r.height.getInt(screen);
			int gx0 = w / 2 + OX;
			int gy0 = h / 2 + OY;
			// 5P 面板底自适应（0110 代表窗活证：blockScan 全量 54 枚＝6 行溢出定高面板）——
			// 真源制式自洽：PANEL_BOT(180) 恰＝5 行界（gy0 60＋5×24），故 n≤42 时 max 取 180
			// ＝真源原形零变化；超量随行扩（扫描语义的布局推论，非进口制式——picker 无分页，
			// container 分页面禁抄）。
			int rows = (s.ids.length + COLS - 1) / COLS;
			int panelBot = Math.max(PANEL_BOT, gy0 + rows * CELL);
			rect(r, w / 2 - PANEL_HALF, PANEL_TOP, w / 2 + PANEL_HALF, panelBot, PANEL_C1, PANEL_C2);
			int hover = hit(s.ids.length, gx0, gy0, mouseX, mouseY);
			if (hover >= 0) {
				int hx = gx0 + (hover % COLS) * CELL;
				int hy = gy0 + (hover / COLS) * CELL;
				rect(r, hx + HOVER_X1, hy + HOVER_Y1, hx + HOVER_X2, hy + HOVER_Y2, HOVER_C1, HOVER_C2);
			}
			Object mc = r.mc.get(screen);
			r.text.invoke(null, r.font.get(screen), TITLE, w / 2, TITLE_Y, Integer.valueOf(TITLE_COLOR));
			drawIcons(r, s.ids, mc, gx0, gy0, hover);
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] picker core draw FAILED: " + t);
		}
	}

	/** 薄壳 clickHook 转发面（＝叶 a(int,int,int)：左键命中＝pickBlock 直写选中槽＋关屏）。 */
	public static void onClick(Object screen, int mouseX, int mouseY, int button) {
		State s = SCREENS.get(screen);
		if (s == null || button != 0) {
			return;
		}
		try {
			Resolved r = s.r;
			int w = r.width.getInt(screen);
			int h = r.height.getInt(screen);
			int k = hit(s.ids.length, w / 2 + OX, h / 2 + OY, mouseX, mouseY);
			if (k >= 0) {
				PickerHooks.pickBlock(r.mc.get(screen), s.ids[k]);
			}
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] picker core click FAILED: " + t);
		}
	}

	// ---- 内部 ----

	private static int[] loadIds(Anchor a) throws Exception {
		// 5P 换道（用户裁定 2026-12-22：存量换道＋代表窗）：pickerRefs.supplyMode=="blockScan"
		// ⇒ 方块注册表 ID 序全扫描（非空⇒供源＝container blockScan 5J 同制，rebuildRefs.
		// blockArrayField 在册源＝图标路同源）；键缺省＝旧 Session 精选名单路（supplyList）零回归。
		if (a.l2PickerRefs != null && "blockScan".equals(a.l2PickerRefs.get("supplyMode"))) {
			Object[] reg = PickerHooks.blockArray();
			int[] tmp = new int[reg.length];
			int n = 0;
			for (Object blk : reg) {
				if (blk != null) {
					int id = PickerHooks.blockId(blk);
					if (id >= 0) {
						tmp[n++] = id;
					}
				}
			}
			int[] ids = new int[n];
			System.arraycopy(tmp, 0, ids, 0, n);
			return ids;
		}
		List<Object> blocks = PickerHooks.supply();
		int[] ids = new int[blocks.size()];
		for (int k = 0; k < ids.length; k++) {
			ids[k] = PickerHooks.blockId(blocks.get(k));
		}
		return ids;
	}

	private static Resolved resolved(String versionKey, Anchor a, Class<?> shellCls) throws Exception {
		Resolved r = RES.get(versionKey);
		if (r != null) {
			return r;
		}
		Map<String, Object> pr = a.l2PickerRefs;
		r = new Resolved();
		r.mc = fieldOf(shellCls, Anchor.fieldName((String) pr.get("screenMc")));
		r.width = fieldOf(shellCls, Anchor.fieldName((String) pr.get("screenWidth")));
		r.height = fieldOf(shellCls, Anchor.fieldName((String) pr.get("screenHeight")));
		r.font = fieldOf(shellCls, Anchor.fieldName((String) pr.get("screenFont")));
		ClassLoader loader = shellCls.getClassLoader();
		r.rect = staticMethod(a, (String) pr.get("rectHook"), loader,
				new Class<?>[] { int.class, int.class, int.class, int.class, int.class, int.class });
		String fd = Anchor.fieldDesc((String) pr.get("screenFont"));
		Class<?> fontCls = Class.forName(fd.substring(1, fd.length() - 1).replace('/', '.'), false, loader);
		r.text = staticMethod(a, (String) pr.get("textHook"), loader,
				new Class<?>[] { fontCls, String.class, int.class, int.class, int.class });
		RES.put(versionKey, r);
		return r;
	}

	/** 助手静态法（rectHook/textHook 三元 owner|name:desc——owner＝声明宿主，沿链兜底）。 */
	private static Method staticMethod(Anchor a, String triple, ClassLoader loader, Class<?>[] params)
			throws Exception {
		int p = triple.indexOf('|');
		String owner = p < 0 ? a.l2PickerBase : triple.substring(0, p);
		String rest = triple.substring(p + 1);
		String name = rest.substring(0, rest.indexOf(':'));
		for (Class<?> c = Class.forName(owner.replace('/', '.'), false, loader); c != null
				&& c != Object.class; c = c.getSuperclass()) {
			try {
				Method m = c.getDeclaredMethod(name, params);
				m.setAccessible(true);
				return m;
			} catch (NoSuchMethodException ignored) {
			}
		}
		throw new NoSuchMethodException(triple + " not in " + owner + " hierarchy");
	}

	private static void rect(Resolved r, int x1, int y1, int x2, int y2, int c1, int c2) throws Exception {
		r.rect.invoke(null, Integer.valueOf(x1), Integer.valueOf(y1), Integer.valueOf(x2),
				Integer.valueOf(y2), Integer.valueOf(c1), Integer.valueOf(c2));
	}

	/** 命中区抄原生 b(II)I：x∈[cx-3,cx+21]、y∈[cy-9,cy+15]；越界返回 -1（叶同制）。 */
	private static int hit(int n, int gx0, int gy0, int mx, int my) {
		for (int k = 0; k < n; k++) {
			int cx = gx0 + (k % COLS) * CELL;
			int cy = gy0 + (k / COLS) * CELL;
			if (mx >= cx + HIT_X1 && mx <= cx + HIT_X2 && my >= cy + HIT_Y1 && my <= cy + HIT_Y2) {
				return k;
			}
		}
		return -1;
	}

	/** 等轴立方图标（叶 drawIcons 逐句等价：terrain 绑定＋受光段＋210/45 制式＋hover 1.6）。 */
	private static void drawIcons(Resolved r, int[] ids, Object mc, int gx0, int gy0, int hover) {
		try {
			final Object rb = PickerHooks.renderBlocks();
			GL11.glBindTexture(3553, PickerHooks.terrainTex(mc));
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
			System.out.println("[CreativeRedo] picker core icon FAILED: " + t);
		}
	}

	/** 物品光照开段＝叶 beginLit 逐句（rotX180 置光＋NORMALIZE）。 */
	private static void beginLit() {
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

	/** 关段＝NORMALIZE off＋disableStandardItemLighting（收尾回 GuiIngame 每帧基线态＝零泄漏）。 */
	private static void endLit() {
		try {
			GL11.glDisable(2977); // NORMALIZE
			PickerHooks.itemLighting(false);
		} catch (Throwable ignored) {
		}
	}

	private static Field fieldOf(Class<?> start, String name) throws NoSuchFieldException {
		for (Class<?> c = start; c != null && c != Object.class; c = c.getSuperclass()) {
			try {
				Field f = c.getDeclaredField(name);
				f.setAccessible(true);
				return f;
			} catch (NoSuchFieldException ignored) {
			}
		}
		throw new NoSuchFieldException(name + " not in " + start.getName() + " hierarchy");
	}
}
