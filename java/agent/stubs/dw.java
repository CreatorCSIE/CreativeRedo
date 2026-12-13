/** 编译期 stub（Container，b1.7.3=dw extends Object，abstract，默认包）——本窗 javap 实证：
 *  e=槽表（GuiContainer 渲染/命中全读 e）、d=追踪堆表、f=windowId；a(gp)V=protected addSlot
 *  （置 slot.a=全局号）；a(IIZLgs)Liz;=doClick（694 偏移状态机，光标走 ix.i()/b()）；
 *  a(I)Liz;=shift 取堆钩子；a(iz,int,int,boolean)V=merge 助手；b(gs)Z=canTakeStack（abstract）。
 *  不入 jar。 */
public abstract class dw {

	public java.util.List e;
	public int f;

	public dw() {
	}

	protected void a(gp slot) {
	}

	public abstract boolean b(gs player);

	public iz a(int slotId) {
		return null;
	}

	protected void a(iz stack, int from, int to, boolean reverse) {
	}

	public iz a(int slotId, int button, boolean shift, gs player) {
		return null;
	}
}
