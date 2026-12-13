package net.minecraft.client.c.a;

/** 编译期 stub（GuiContainer，0223=net/minecraft/client/c/a/j）——容器盘直链所需成员面
 *  （本窗 javap 逐项对齐）：a=窗宽/i=窗高/j=Slot 列表（protected，子类跨包直写＝JVMS
 *  6.6.2.1）、d()=背景抽象钩（a(IIF)V@30 调用位＝屏幕坐标绘制，同 0130 h.d 制式）、
 *  e_()=前景文字层钩（a(IIF)V@432 槽段后调用＝0130 h.c 同位异名）、a()V tick。
 *  l＝carried 实物 **private**（本窗 javap 字段区钉死，与 0130 r6 勘正同形）＝盘类侧
 *  反射按类型定位。a(IIF)V/a(III)V/a(CI)V 皆 final（protected final 实证）不声明。
 *  不入 agent jar。 */
public abstract class j extends net.minecraft.client.c.i {

	protected int a;
	protected int i;
	protected java.util.List j;
	private net.minecraft.a.bx.k l;

	public j() {
	}

	public void a() {
	}

	protected void e_() {
	}

	protected abstract void d();
}
