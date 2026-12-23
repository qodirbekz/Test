import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;

import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;

/** Build step: old class file version, StringBuffer instead of StringBuilder, and the drawn icon. */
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
		icon(out.resolve("icon.png").toFile());
	}

	static void icon(File f) throws Exception {
		BufferedImage b = new BufferedImage(96, 96, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = b.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setPaint(new GradientPaint(0, 0, new Color(0x0A1030), 0, 96, new Color(0x2E4A8A)));
		g.fill(new RoundRectangle2D.Float(0, 0, 96, 96, 22, 22));
		g.setColor(new Color(0xE8F0FF));
		g.fill(new Ellipse2D.Float(16, 14, 60, 60));
		g.setColor(new Color(0x35E8D8));
		g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(new Line2D.Float(50, 44, 92, 4));
		g.setColor(new Color(0x1C2748)); // falcon with spread wings
		g.fill(new Polygon(new int[] {48, 90, 78, 72, 62, 56, 48, 40, 34, 24, 18, 6}, new int[] {40, 30, 48, 52, 58, 78, 90, 78, 58, 52, 48, 30}, 12));
		g.fill(new Ellipse2D.Float(39, 30, 18, 20));
		g.setColor(new Color(0xFFA928));
		g.fill(new Polygon(new int[] {42, 54, 48}, new int[] {42, 42, 54}, 3));
		g.setColor(new Color(0x35E8D8));
		g.fill(new RoundRectangle2D.Float(41, 36, 14, 4, 4, 4));
		javax.imageio.ImageIO.write(b, "png", f);
	}
}
