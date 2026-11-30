import java.nio.file.Files;
import java.nio.file.Path;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Patches the game classes of "Call of Duty Bluetooth" (m3gworks engine):
 *
 *  y  (Bluetooth host)   acceptAndOpen() result goes through BtLink.wrap()
 *  av (Bluetooth client) Connector.open() -> BtLink.open() (checks, retries),
 *                        first wait()  -> BtLink.waitInquiry(...) (time limit),
 *                        second wait() -> BtLink.waitSearch(...)  (time limit)
 *  t  (match canvas)     pointer events -> CodTouch, controls drawn at the end of e()
 *  b  (menu canvas)      pointer events -> CodTouch, flushGraphics() -> CodTouch.menuFlush()
 *
 * Class files keep their version and get no frames (they are 45.3 / CLDC).
 *
 * Usage: java PatchCod <class dir in> <class dir out>
 */
public class PatchCod {
	static final String G = "Ljavax/microedition/lcdui/Graphics;";
	static final int[] hits = new int[8];

	public static void main(String[] args) throws Exception {
		Path in = Path.of(args[0]);
		Path out = Path.of(args[1]);
		patch(in, out, "y");
		patch(in, out, "av");
		patch(in, out, "t");
		patch(in, out, "b");
		// y.accept, av.open, av.wait1, av.wait2, t.draw, b.flush (>=1)
		if (hits[0] != 1 || hits[1] != 1 || hits[2] != 1 || hits[3] != 1 || hits[4] != 1 || hits[5] < 1) {
			throw new IllegalStateException("unexpected game code: " + java.util.Arrays.toString(hits));
		}
		System.out.println("patched: " + java.util.Arrays.toString(hits));
	}

	static void patch(Path in, Path out, final String cls) throws Exception {
		ClassReader cr = new ClassReader(Files.readAllBytes(in.resolve(cls + ".class")));
		ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
		ClassVisitor cv = new ClassVisitor(Opcodes.ASM9, cw) {
			@Override
			public MethodVisitor visitMethod(int acc, String name, String desc, String sig, String[] ex) {
				if (name.startsWith("pointer") && (cls.equals("t") || cls.equals("b"))) {
					throw new IllegalStateException(cls + " already has " + name);
				}
				MethodVisitor mv = super.visitMethod(acc, name, desc, sig, ex);
				if (cls.equals("y") && name.equals("run")) {
					return new MethodVisitor(Opcodes.ASM9, mv) {
						@Override
						public void visitMethodInsn(int op, String owner, String n, String d, boolean itf) {
							super.visitMethodInsn(op, owner, n, d, itf);
							if (n.equals("acceptAndOpen") && owner.equals("javax/microedition/io/StreamConnectionNotifier")) {
								super.visitMethodInsn(Opcodes.INVOKESTATIC, "BtLink", "wrap",
										"(Ljavax/microedition/io/StreamConnection;)Ljavax/microedition/io/StreamConnection;", false);
								hits[0]++;
							}
						}
					};
				}
				if (cls.equals("av") && name.equals("run")) {
					return new MethodVisitor(Opcodes.ASM9, mv) {
						int waits;

						@Override
						public void visitMethodInsn(int op, String owner, String n, String d, boolean itf) {
							if (op == Opcodes.INVOKESTATIC && owner.equals("javax/microedition/io/Connector") && n.equals("open")
									&& d.equals("(Ljava/lang/String;)Ljavax/microedition/io/Connection;")) {
								super.visitMethodInsn(Opcodes.INVOKESTATIC, "BtLink", "open", d, false);
								hits[1]++;
								return;
							}
							if (op == Opcodes.INVOKEVIRTUAL && n.equals("wait") && d.equals("()V")) {
								waits++;
								if (waits == 1) {
									// stack: [this] -> waitInquiry(this, this.d, this, this.h)
									super.visitVarInsn(Opcodes.ALOAD, 0);
									super.visitFieldInsn(Opcodes.GETFIELD, "av", "d", "Ljavax/bluetooth/DiscoveryAgent;");
									super.visitVarInsn(Opcodes.ALOAD, 0);
									super.visitVarInsn(Opcodes.ALOAD, 0);
									super.visitFieldInsn(Opcodes.GETFIELD, "av", "h", "Ljava/util/Vector;");
									super.visitMethodInsn(Opcodes.INVOKESTATIC, "BtLink", "waitInquiry",
											"(Ljava/lang/Object;Ljavax/bluetooth/DiscoveryAgent;Ljavax/bluetooth/DiscoveryListener;Ljava/util/Vector;)V", false);
									hits[2]++;
								} else {
									super.visitMethodInsn(Opcodes.INVOKESTATIC, "BtLink", "waitSearch", "(Ljava/lang/Object;)V", false);
									hits[3]++;
								}
								return;
							}
							super.visitMethodInsn(op, owner, n, d, itf);
						}
					};
				}
				if (cls.equals("t") && name.equals("e") && desc.equals("()V")) {
					return new MethodVisitor(Opcodes.ASM9, mv) {
						@Override
						public void visitInsn(int op) {
							if (op == Opcodes.RETURN) {
								super.visitVarInsn(Opcodes.ALOAD, 0);
								super.visitFieldInsn(Opcodes.GETFIELD, "t", "d", G);
								super.visitVarInsn(Opcodes.ALOAD, 0);
								super.visitMethodInsn(Opcodes.INVOKESTATIC, "CodTouch", "draw", "(" + G + "Lt;)V", false);
								hits[4]++;
							}
							super.visitInsn(op);
						}
					};
				}
				if (cls.equals("b")) {
					return new MethodVisitor(Opcodes.ASM9, mv) {
						@Override
						public void visitMethodInsn(int op, String owner, String n, String d, boolean itf) {
							if (op == Opcodes.INVOKEVIRTUAL && n.equals("flushGraphics") && d.equals("()V")) {
								super.visitMethodInsn(Opcodes.INVOKESTATIC, "CodTouch", "menuFlush", "(Lw;)V", false);
								hits[5]++;
								return;
							}
							super.visitMethodInsn(op, owner, n, d, itf);
						}
					};
				}
				return mv;
			}

			@Override
			public void visitEnd() {
				if (cls.equals("t")) {
					pointer("pointerPressed", "press", "Lt;");
					pointer("pointerDragged", "drag", "Lt;");
					pointer("pointerReleased", "release", "Lt;");
				} else if (cls.equals("b")) {
					pointer("pointerPressed", "menuPress", "Lw;");
					pointer("pointerDragged", "menuDrag", "Lw;");
					pointer("pointerReleased", "menuRelease", "Lw;");
				}
				super.visitEnd();
			}

			private void pointer(String name, String target, String type) {
				MethodVisitor mv = super.visitMethod(Opcodes.ACC_PUBLIC, name, "(II)V", null, null);
				mv.visitCode();
				mv.visitVarInsn(Opcodes.ALOAD, 0);
				mv.visitVarInsn(Opcodes.ILOAD, 1);
				mv.visitVarInsn(Opcodes.ILOAD, 2);
				mv.visitMethodInsn(Opcodes.INVOKESTATIC, "CodTouch", target, "(" + type + "II)V", false);
				mv.visitInsn(Opcodes.RETURN);
				mv.visitMaxs(0, 0);
				mv.visitEnd();
			}
		};
		cr.accept(cv, 0);
		Files.write(out.resolve(cls + ".class"), cw.toByteArray());
	}
}
