package net.minecraft.client.b;

/** 编译期 stub（合并形：0110=b/j 绘图助手父面＋0130=b/j GuiScreen 面，design-0130 §4-6，
 *  不入 jar）。descriptor 无撞：drawString 参型 b/i vs b/l 区分；drawRect(IIIII)V 两组同形
 *  由 m 兜底——0110 运行期 b/j 实身自声明该法（owner=j 直命中），0130 运行期实身无此静态法
 *  则沿超类 b/m 解析命中（JVMS 5.4.3.3，LinkCheck 离线实证兜底）。 */
public class j extends m {

	// ---- 0130 GuiScreen 面（本窗 javap 逐项对齐，不入 jar）----
	protected net.minecraft.client.d b;
	public int c;
	public int d;
	protected java.util.List e;
	public boolean f;
	protected l g;

	public void a(int mouseX, int mouseY) {
	}

	protected void a(char key, int keyCode) {
	}

	protected void a(int mouseX, int mouseY, int button) {
	}

	public final void a(net.minecraft.client.d mc, int width, int height) {
	}

	// ---- 0110 b/j 助手面（PickerScreen0110 直链，owner=b/j）----
	protected static void a(int x, int y, int w, int h, int color) {
	}

	protected static void a(int x, int y, int w, int h, int color, int alpha) {
	}

	public static void a(i font, String text, int x, int y, int color) {
	}
}
