import java.nio.file.Files;
import java.nio.file.Path;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Patches the game canvas "e" of Art of War 2 Online.
 *
 * 1. Frame time. The main loop (e.run) sleeps until
 *        100 / (inGame && phase == 3 ? battleSpeed : 1)   ms
 *    have passed, i.e. 10 FPS everywhere. Phase 3 is the battle simulation,
 *    whose speed is tied to the frame rate, so it is left alone. Everywhere
 *    else (menus, lobby, map, unit placement) the base becomes MENU_MS.
 *    Those screens only redraw and cull there; game time uses the clock.
 *
 * 2. Repaint wait. e.a(boolean) calls repaint() and then spins on
 *    Thread.yield() until paint() has run. On Android this burns a CPU core
 *    (also while the app is in the background). It now sleeps 1 ms per check.
 *
 * Usage: java PatchAow <e.class in> <e.class out> <menu frame ms>
 */
public class PatchAow {
	public static void main(String[] args) throws Exception {
		final int menuMs = Integer.parseInt(args[2]);
		ClassReader cr = new ClassReader(Files.readAllBytes(Path.of(args[0])));
		if (!"e".equals(cr.getClassName())) {
			throw new IllegalStateException("not the game canvas: " + cr.getClassName());
		}
		ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
		final int[] hits = new int[2];
		ClassVisitor cv = new ClassVisitor(Opcodes.ASM9, cw) {
			@Override
			public MethodVisitor visitMethod(int acc, String name, String desc, String sig, String[] ex) {
				MethodVisitor mv = super.visitMethod(acc, name, desc, sig, ex);
				if (name.equals("run") && desc.equals("()V")) {
					return new FrameTime(mv, menuMs, hits);
				}
				if (name.equals("a") && desc.equals("(Z)V")) {
					return new MethodVisitor(Opcodes.ASM9, mv) {
						@Override
						public void visitMethodInsn(int op, String owner, String n, String d, boolean itf) {
							if (op == Opcodes.INVOKESTATIC && owner.equals("java/lang/Thread") && n.equals("yield")) {
								super.visitInsn(Opcodes.LCONST_1);
								super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Thread", "sleep", "(J)V", false);
								hits[1]++;
								return;
							}
							super.visitMethodInsn(op, owner, n, d, itf);
						}
					};
				}
				return mv;
			}
		};
		cr.accept(cv, 0);
		if (hits[0] != 1 || hits[1] != 1) {
			throw new IllegalStateException("unexpected game code: frame=" + hits[0] + " wait=" + hits[1]);
		}
		Files.write(Path.of(args[1]), cw.toByteArray());
	}

	/**
	 * Finds "bipush 100; aload_0; getfield e.j:Z" (the start of the sleep
	 * expression) and turns the 100 into (j && a == 3 ? 100 : menuMs).
	 */
	static final class FrameTime extends MethodVisitor {
		private final int menuMs;
		private final int[] hits;
		private int state; // 0 idle, 1 saw bipush 100, 2 saw aload_0 after it

		FrameTime(MethodVisitor mv, int menuMs, int[] hits) {
			super(Opcodes.ASM9, mv);
			this.menuMs = menuMs;
			this.hits = hits;
		}

		private void flush() {
			if (state >= 1) {
				super.visitIntInsn(Opcodes.BIPUSH, 100);
			}
			if (state >= 2) {
				super.visitVarInsn(Opcodes.ALOAD, 0);
			}
			state = 0;
		}

		@Override
		public void visitIntInsn(int op, int operand) {
			flush();
			if (op == Opcodes.BIPUSH && operand == 100) {
				state = 1;
				return;
			}
			super.visitIntInsn(op, operand);
		}

		@Override
		public void visitVarInsn(int op, int var) {
			if (state == 1 && op == Opcodes.ALOAD && var == 0) {
				state = 2;
				return;
			}
			flush();
			super.visitVarInsn(op, var);
		}

		@Override
		public void visitFieldInsn(int op, String owner, String name, String desc) {
			if (state == 2 && op == Opcodes.GETFIELD && owner.equals("e") && name.equals("j") && desc.equals("Z")) {
				state = 0;
				hits[0]++;
				// base = (this.j && this.a == 3) ? 100 : menuMs
				Label menu = new Label();
				Label done = new Label();
				super.visitVarInsn(Opcodes.ALOAD, 0);
				super.visitFieldInsn(Opcodes.GETFIELD, "e", "j", "Z");
				super.visitJumpInsn(Opcodes.IFEQ, menu);
				super.visitVarInsn(Opcodes.ALOAD, 0);
				super.visitFieldInsn(Opcodes.GETFIELD, "e", "a", "B");
				super.visitInsn(Opcodes.ICONST_3);
				super.visitJumpInsn(Opcodes.IF_ICMPNE, menu);
				super.visitIntInsn(Opcodes.BIPUSH, 100);
				super.visitJumpInsn(Opcodes.GOTO, done);
				super.visitLabel(menu);
				super.visitIntInsn(Opcodes.BIPUSH, menuMs);
				super.visitLabel(done);
				// original code continues: aload_0; getfield j; ... idiv
				super.visitVarInsn(Opcodes.ALOAD, 0);
				super.visitFieldInsn(op, owner, name, desc);
				return;
			}
			flush();
			super.visitFieldInsn(op, owner, name, desc);
		}

		@Override
		public void visitInsn(int op) {
			flush();
			super.visitInsn(op);
		}

		@Override
		public void visitMethodInsn(int op, String owner, String name, String desc, boolean itf) {
			flush();
			super.visitMethodInsn(op, owner, name, desc, itf);
		}

		@Override
		public void visitJumpInsn(int op, Label l) {
			flush();
			super.visitJumpInsn(op, l);
		}

		@Override
		public void visitLabel(Label l) {
			flush();
			super.visitLabel(l);
		}

		@Override
		public void visitLdcInsn(Object v) {
			flush();
			super.visitLdcInsn(v);
		}

		@Override
		public void visitTypeInsn(int op, String t) {
			flush();
			super.visitTypeInsn(op, t);
		}

		@Override
		public void visitIincInsn(int v, int inc) {
			flush();
			super.visitIincInsn(v, inc);
		}

		@Override
		public void visitTableSwitchInsn(int min, int max, Label dflt, Label... labels) {
			flush();
			super.visitTableSwitchInsn(min, max, dflt, labels);
		}

		@Override
		public void visitLookupSwitchInsn(Label dflt, int[] keys, Label[] labels) {
			flush();
			super.visitLookupSwitchInsn(dflt, keys, labels);
		}

		@Override
		public void visitMultiANewArrayInsn(String d, int dims) {
			flush();
			super.visitMultiANewArrayInsn(d, dims);
		}

		@Override
		public void visitLineNumber(int line, Label start) {
			flush();
			super.visitLineNumber(line, start);
		}

		@Override
		public void visitMaxs(int s, int l) {
			flush();
			super.visitMaxs(s, l);
		}
	}
}
