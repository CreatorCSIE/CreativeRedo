package net.minecraft.client.c.a;

/** 编译期 stub（Slot，0223=net/minecraft/client/c/a/g）——成员面与本窗 javap 逐项一致
 *  （a/b/c/d public final、a(k)Z canTake＝非 final＝SupplySlot 覆写位（0130 为无参 a()Z，
 *  代际形差在册）、a(II)Z isMouseOver public final、ctor public）。不入 agent jar。 */
public class g {

	public final int a;
	public final int b;
	public final int c;
	public final net.minecraft.a.b d;
	private final j e;

	public g(j gui, net.minecraft.a.b inv, int slot, int x, int y) {
		this.a = slot;
		this.b = x;
		this.c = y;
		this.d = inv;
		this.e = gui;
	}

	public final boolean a(int mouseX, int mouseY) {
		return false;
	}

	public void a() {
	}

	public boolean a(net.minecraft.a.bx.k stack) {
		return true;
	}

	public final void b(net.minecraft.a.bx.k stack) {
	}
}
