import java.nio.file.Files;
import java.nio.file.Path;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/**
 * Rewrites javac output as 45.3 class files without frames or debug info,
 * like the game's own classes (javac must be run with -XDstringConcat=inline
 * and without lambdas or class literals).
 *
 * Usage: java Downgrade <in.class> <out.class>
 */
public class Downgrade {
	public static void main(String[] args) throws Exception {
		ClassReader cr = new ClassReader(Files.readAllBytes(Path.of(args[0])));
		ClassWriter cw = new ClassWriter(0);
		cr.accept(new ClassVisitor(Opcodes.ASM9, cw) {
			@Override
			public void visit(int v, int acc, String name, String sig, String sup, String[] itf) {
				super.visit(Opcodes.V1_1, acc, name, null, sup, itf);
			}

			@Override
			public void visitSource(String s, String d) {
			}

			@Override
			public void visitNestHost(String h) {
			}

			@Override
			public void visitNestMember(String m) {
			}
		}, ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG);
		Files.write(Path.of(args[1]), cw.toByteArray());
	}
}
