/** 编译期 stub（GuiContainer，0630=hj extends dc，abstract，默认包）——design-3c.md A3 本窗
 *  javap 实证：a/h=xSize/ySize、j=槽表 List；a(F)V=背景层（protected abstract）、a(IIF)V=drawScreen、
 *  a(III)V=点击机、b(III)V=滚轮支、a()V=onGuiClosed。l=carried 为 private——不声明进 stub
 *  （agent 侧走反射 Field，design-3c.md B5/B13）。不入 jar。 */
public abstract class hj extends dc {

	protected int a;
	protected int h;
	protected java.util.List j;

	public hj() {
	}

	public void a(int mouseX, int mouseY, float partial) {
	}

	protected abstract void a(float partial);

	protected void a(int mouseX, int mouseY, int button) {
	}

	protected void b(int mouseX, int mouseY, int button) {
	}

	public void a() {
	}
}
