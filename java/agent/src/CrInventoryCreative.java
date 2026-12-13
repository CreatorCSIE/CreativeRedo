/**
 * b1.7.3 创造 tmp 库存（Phase 3 spec §4，b1.8 InventoryBasic("tmp",72) 同构）：
 * 72 槽纯内存表，implements 游戏 lw（stubs 编译面，运行期同 loader 直链真接口——
 * 描述符逐位对表，spec §7 风险 3）。分页重填由 CrContainerCreative.fillPage 驱动。
 * 关屏 clear()＝spec §6「关屏后 tmp 清空」验收位。默认包（继承/实现游戏混淆接口所需，
 * AGENTS.md 织入 3 单 loader 直链路线，承 Phase 2 stubs 先例）。
 */
public final class CrInventoryCreative implements lw {

	private final iz[] slots = new iz[72];

	public int a() {
		return slots.length;
	}

	public iz f_(int index) {
		return index >= 0 && index < slots.length ? slots[index] : null;
	}

	public iz a(int index, int count) {
		if (index < 0 || index >= slots.length || slots[index] == null) {
			return null;
		}
		iz stack = slots[index];
		if (stack.a <= count) {
			slots[index] = null;
			return stack;
		}
		iz split = stack.a(count);
		if (stack.a == 0) {
			slots[index] = null;
		}
		return split;
	}

	public void a(int index, iz stack) {
		if (index >= 0 && index < slots.length) {
			slots[index] = stack;
		}
	}

	public String c() {
		return "tmp";
	}

	public int d() {
		return 64;
	}

	public void y_() {
	}

	public boolean a_(gs player) {
		return true;
	}

	void clear() {
		for (int i = 0; i < slots.length; i++) {
			slots[i] = null;
		}
	}
}
