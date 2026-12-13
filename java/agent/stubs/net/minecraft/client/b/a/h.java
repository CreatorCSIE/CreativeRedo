package net.minecraft.client.b.a;

/** 编译期 stub（GuiContainer，0130=net/minecraft/client/b/a/h）——容器盘直链所需成员面：
 *  a=窗宽(176)/i=窗高(166)/j=Slot 列表（protected，子类跨包直写＝JVMS 6.6.2.1）、
 *  c()=文字层钩、d()=背景抽象钩（基类 a(II)V 在 translate 前调用＝屏幕坐标绘制）。
 *  a(II)V/a(III)V/a(CI)V 均 final 不声明（子类不可覆写面，运行期沿实身继承）。不入 agent jar。 */
public abstract class h extends net.minecraft.client.b.j {

	protected int a;
	protected int i;
	protected java.util.List j;
	/** carried（光标堆）——r6 勘正：实物 **private**（本窗 javap 字段区钉死，a/i/j 才是
	 *  protected），盘类直写必炸 IllegalAccessError＝改反射读写（CARRIED 助手）。 */
	private net.minecraft.a.c.i l;

	public h() {
	}

	/** tick（每帧，原生 b/a/d 合成轮询实证调用侧）＝carried 回写＋本盘滚轮/拖拽轮询钩位。 */
	public void a() {
	}

	protected void c() {
	}

	protected abstract void d();
}
