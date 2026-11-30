import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.SimpleRemapper;

/**
 * Renames BtNet to "f" and its public members to the obfuscated names the
 * game calls, then rewrites the class files as version 45.3 (like the rest of
 * the game) without StackMapTable frames.
 *
 * Usage: java Remap <classes-in-dir> <out-dir>
 */
public class Remap {
	public static void main(String[] args) throws Exception {
		Path inDir = Path.of(args[0]);
		Path outDir = Path.of(args[1]);

		Map<String, String> m = new HashMap<>();
		m.put("BtNet", "f");
		m.put("BtNet.inst", "a");
		m.put("BtNet.devNames", "a");
		m.put("BtNet.apiStart(Ljava/lang/String;IZ)Z", "a");
		m.put("BtNet.apiState()I", "a");
		m.put("BtNet.apiSelect(I)Z", "a");
		m.put("BtNet.apiSend([B)Z", "a");
		m.put("BtNet.apiRecv([B)Z", "b");
		m.put("BtNet.apiReady()Z", "a");
		m.put("BtNet.apiClose()V", "a");
		SimpleRemapper remapper = new SimpleRemapper(m);

		String[][] files = {{"BtNet.class", "f.class"}, {"BtWatch.class", "BtWatch.class"},
				{"TouchPad.class", "TouchPad.class"}};
		for (String[] f : files) {
			ClassReader cr = new ClassReader(Files.readAllBytes(inDir.resolve(f[0])));
			ClassWriter cw = new ClassWriter(0);
			ClassVisitor down = new ClassVisitor(Opcodes.ASM9, cw) {
				@Override
				public void visit(int version, int access, String name, String sig, String superName, String[] itf) {
					super.visit(Opcodes.V1_1, access, name, null, superName, itf);
				}

				@Override
				public void visitSource(String source, String debug) {
					// drop
				}

				@Override
				public void visitNestHost(String nestHost) {
					// not valid in old class files
				}

				@Override
				public void visitNestMember(String nestMember) {
					// not valid in old class files
				}
			};
			cr.accept(new ClassRemapper(down, remapper), ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG);
			Files.write(outDir.resolve(f[1]), cw.toByteArray());
		}
	}
}
