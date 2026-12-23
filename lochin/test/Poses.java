import java.awt.image.BufferedImage;
import java.lang.reflect.Constructor;

import javax.microedition.lcdui.Graphics;

/** Draws every figure in several poses, enlarged, to check the joints. Args: file. */
public class Poses {
	public static void main(String[] a) throws Exception {
		BufferedImage b = new BufferedImage(1500, 1000, 1);
		Constructor<Graphics> c = Graphics.class.getDeclaredConstructor(BufferedImage.class);
		c.setAccessible(true);
		Gfx.g = c.newInstance(b);
		Gfx.W = 1500;
		Gfx.H = 1000;
		Gfx.z = 3.2f;
		Gfx.vw = 1500 / 3.2f;
		Gfx.vh = 1000 / 3.2f;
		Gfx.rect(0, 0, 500, 400, 0x6A7488);
		Art.size();
		for (int s = 0; s < 5; s++) {
			float[][] p = {Fig.pose(0.08f, 0.25f, 0.9f, -0.35f, 0.35f, 0.28f, 0.02f, -0.22f, -0.38f, 0.4f).clone(),
					Fig.run(0.9f, 0.9f).clone(), Fig.run(2.6f, 0.9f).clone(),
					Fig.pose(0.4f, 1.55f, 1.55f, -0.7f, 0.4f, 0.8f, 0.1f, -0.6f, -0.9f, 1).clone(),
					Fig.pose(-0.55f, -0.7f, 0.2f, 1.1f, 1.9f, 1.5f, 1.5f, -0.35f, -0.4f, 0).clone(),
					Fig.pose(0.5f, 3.14f, 3.14f, 2.4f, 2.9f, 0.8f, 0, -0.3f, -0.9f, 0).clone(),
					Fig.pose(0.05f, 0.5f, 1.5f, -0.2f, 0.6f, 0.18f, 0.05f, -0.2f, -0.3f, 0).clone(),
					Fig.pose(-0.25f, -2.4f, -2.7f, 0.6f, 1.4f, 0.3f, 0, -0.4f, -0.7f, 1).clone()};
			for (int i = 0; i < p.length; i++) {
				float x = 28 + i * 58, y = 56 + s * 62;
				Gfx.line(x - 20, y, x + 20, y, 0x303848);
				Fig.draw(s, x, y, i == 7 ? -1 : 1, p[i], i != 5, 0, i == 5 || i == 3, 10);
			}
		}
		javax.imageio.ImageIO.write(b, "png", new java.io.File(a[0]));
	}
}
