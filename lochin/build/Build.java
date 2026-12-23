import java.io.File;
import java.nio.file.*;

import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;

/** Build step: old class file version, StringBuffer instead of StringBuilder. */
public class Build {
	public static void main(String[] a) throws Exception {
		Path in = Path.of(a[0]), out = Path.of(a[1]);
		Files.createDirectories(out);
		for (File f : in.toFile().listFiles((d, n) -> n.endsWith(".class"))) {
			ClassWriter cw = new ClassWriter(0);
			ClassVisitor old = new ClassVisitor(Opcodes.ASM9, cw) {
				public void visit(int v, int acc, String n, String s, String sup, String[] i) {
					super.visit(Opcodes.V1_3, acc, n, null, sup, i);
				}
			};
			new ClassReader(Files.readAllBytes(f.toPath())).accept(
					new ClassRemapper(old, new SimpleRemapper("java/lang/StringBuilder", "java/lang/StringBuffer")),
					ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG);
			Files.write(out.resolve(f.getName()), cw.toByteArray());
		}
	}
}
