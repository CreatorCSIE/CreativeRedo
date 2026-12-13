/**
 * a1.1.2 代创造 tmp 库存（Phase 3 3C，design-3c.md B12；r02 勘误＝纹理真容 8×9=72 槽）：
 * 纯内存表，implements 游戏 gh（stubs 编译面，运行期同 loader 直链真接口——描述符逐位对表，
 * 承 3B CrInventoryCreative 先例）。分页重填由 CrGuiAlpha.fillPage 驱动；
 * 关屏 clear()＝spec §6 关屏清理验收位。
 * 默认包（实现游戏混淆接口所需，AGENTS.md 织入 3 单 loader 直链路线）。
 */
public final class CrInvAlpha implements gh {

	private final ev[] slots = new ev[72];

	public int c() {
		return slots.length;
	}

	public ev c(int index) {
		return index >= 0 && index < slots.length ? slots[index] : null;
	}

	public ev a(int index, int count) {
		if (index < 0 || index >= slots.length || slots[index] == null) {
			return null;
		}
		ev stack = slots[index];
		if (stack.a <= count) {
			slots[index] = null;
			return stack;
		}
		ev split = stack.a(count);
		if (stack.a == 0) {
			slots[index] = null;
		}
		return split;
	}

	public void a(int index, ev stack) {
		if (index >= 0 && index < slots.length) {
			slots[index] = stack;
		}
	}

	public String d() {
		return "tmp";
	}

	public int e() {
		return 64;
	}

	public void j_() {
	}

	void clear() {
		for (int i = 0; i < slots.length; i++) {
			slots[i] = null;
		}
	}
}
