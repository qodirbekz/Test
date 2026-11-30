import java.nio.file.Files;
import java.nio.file.Path;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Hooks the game canvas "b" up to TouchPad:
 *  - paint(g): TouchPad.frame(this, g) first, TouchPad.draw(b.i) before every return
 *  - adds pointerPressed/Dragged/Released(int,int) calling TouchPad.press/drag/release
 *
 * b.i is the game's current screen (63 = match). Nothing else in b changes.
 * Writes a 45.3 class without frames; the CLDC StackMap attribute is dropped
 * (J2ME Loader does not use it).
 *
 * Usage: java PatchCanvas <b.class in> <b.class out>
 */
public class PatchCanvas {
	static final String G = "Ljavax/microedition/lcdui/Graphics;";

	public static void main(String[] args) throws Exception {
		ClassReader cr = new ClassReader(Files.readAllBytes(Path.of(args[0])));
		if (!"b".equals(cr.getClassName())) {
			throw new IllegalStateException("not the game canvas: " + cr.getClassName());
		}
		ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
		final boolean[] patched = new boolean[1];
		ClassVisitor cv = new ClassVisitor(Opcodes.ASM9, cw) {
			@Override
			public MethodVisitor visitMethod(int acc, String name, String desc, String sig, String[] ex) {
				if (name.startsWith("pointer")) {
					throw new IllegalStateException("b already has " + name);
				}
				MethodVisitor mv = super.visitMethod(acc, name, desc, sig, ex);
				if (!name.equals("paint") || !desc.equals("(" + G + ")V")) {
					return mv;
				}
				patched[0] = true;
				return new MethodVisitor(Opcodes.ASM9, mv) {
					@Override
					public void visitCode() {
						super.visitCode();
						super.visitVarInsn(Opcodes.ALOAD, 0);
						super.visitVarInsn(Opcodes.ALOAD, 1);
						super.visitMethodInsn(Opcodes.INVOKESTATIC, "TouchPad", "frame", "(Lb;" + G + ")V", false);
					}

					@Override
					public void visitInsn(int op) {
						if (op == Opcodes.RETURN) {
							super.visitFieldInsn(Opcodes.GETSTATIC, "b", "i", "I");
							super.visitMethodInsn(Opcodes.INVOKESTATIC, "TouchPad", "draw", "(I)V", false);
						}
						super.visitInsn(op);
					}
				};
			}

			@Override
			public void visitEnd() {
				addPointer("pointerPressed", "press");
				addPointer("pointerDragged", "drag");
				addPointer("pointerReleased", "release");
				super.visitEnd();
			}

			private void addPointer(String name, String target) {
				MethodVisitor mv = super.visitMethod(Opcodes.ACC_PUBLIC, name, "(II)V", null, null);
				mv.visitCode();
				mv.visitVarInsn(Opcodes.ALOAD, 0);
				mv.visitVarInsn(Opcodes.ILOAD, 1);
				mv.visitVarInsn(Opcodes.ILOAD, 2);
				mv.visitMethodInsn(Opcodes.INVOKESTATIC, "TouchPad", target, "(Lb;II)V", false);
				mv.visitInsn(Opcodes.RETURN);
				mv.visitMaxs(0, 0);
				mv.visitEnd();
			}
		};
		cr.accept(cv, 0);
		if (!patched[0]) {
			throw new IllegalStateException("paint(Graphics) not found");
		}
		Files.write(Path.of(args[1]), cw.toByteArray());
	}
}
