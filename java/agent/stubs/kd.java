/** 编译期 stub（IInventory，0630=kd，默认包接口）——design-3c.md A2/B12 七法：a()I size、
 *  a(I)Lhw; 取、a(II)Lhw; 拿 n、a(ILhw;)V 置、b()String、c()I maxStack、d()V 更新。
 *  撞名雷：a1.1.2 的 kd=字体——a1.1.2 侧 bh stub 省略 g 字段规避（design-3c.md B4）。不入 jar。 */
public interface kd {

	int a();

	hw a(int index);

	hw a(int index, int count);

	void a(int index, hw stack);

	String b();

	int c();

	void d();
}
