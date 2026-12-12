package com.creativeredo.agent;

import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** hurtChain=rebuild 代际的 attackEntityFrom 方法体首插早退（返回 0＝无伤）。 */
final class HurtGuard {

	private HurtGuard() {
	}

	static void insertEarlyReturn(MethodVisitor mv) {
		Label pass = new Label();
		mv.visitMethodInsn(Opcodes.INVOKESTATIC, "com/creativeredo/agent/CreativeRedoHooks",
				"protectHurt", "()Z", false);
		mv.visitJumpInsn(Opcodes.IFEQ, pass);
		mv.visitInsn(Opcodes.ICONST_0);
		mv.visitInsn(Opcodes.IRETURN);
		mv.visitLabel(pass);
	}
}
