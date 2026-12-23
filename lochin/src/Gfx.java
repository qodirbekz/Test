import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/** Drawing helpers: camera, thick limbs, pixel font. Everything is drawn by code. */
final class Gfx {
	static Graphics g;
	static int W = 240, H = 320;   // screen, pixels
	static float z = 1;            // pixels per world unit
	static float vw = 240, vh = 320; // visible world size
	static float cx, cy;           // camera, world coordinates of the top left corner
	static int ts = 1;             // text scale

	private Gfx() {
	}

	static void size(int w, int h) {
		W = w;
		H = h;
		z = h / 230f;
		if (w / z < 290) {
			z = w / 290f;
		}
		vw = w / z;
		vh = h / z;
		int m = w < h ? w : h;
		ts = m >= 640 ? 4 : m >= 460 ? 3 : m >= 300 ? 2 : 1;
	}

	static int X(float x) {
		return (int) ((x - cx) * z + 16384f) - 16384;
	}

	static int Y(float y) {
		return (int) ((y - cy) * z + 16384f) - 16384;
	}

	static int S(float v) {
		int r = (int) (v * z + 0.5f);
		return r < 1 ? 1 : r;
	}

	static void rect(float x, float y, float w, float h, int c) {
		int x0 = X(x), y0 = Y(y), x1 = X(x + w), y1 = Y(y + h);
		if (x1 <= 0 || y1 <= 0 || x0 >= W || y0 >= H) {
			return;
		}
		if (x0 < 0) x0 = 0;
		if (y0 < 0) y0 = 0;
		if (x1 > W) x1 = W;
		if (y1 > H) y1 = H;
		g.setColor(c);
		g.fillRect(x0, y0, x1 > x0 ? x1 - x0 : 1, y1 > y0 ? y1 - y0 : 1);
	}

	static void line(float x0, float y0, float x1, float y1, int c) {
		g.setColor(c);
		g.drawLine(X(x0), Y(y0), X(x1), Y(y1));
	}

	static void tri(float x0, float y0, float x1, float y1, float x2, float y2, int c) {
		g.setColor(c);
		g.fillTriangle(X(x0), Y(y0), X(x1), Y(y1), X(x2), Y(y2));
	}

	static void quad(float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3, int c) {
		tri(x0, y0, x1, y1, x2, y2, c);
		tri(x0, y0, x2, y2, x3, y3, c);
	}

	static void circ(float x, float y, float r, int c) {
		int d = S(r * 2);
		g.setColor(c);
		g.fillArc(X(x) - d / 2, Y(y) - d / 2, d, d, 0, 360);
	}

	static void ell(float x, float y, float rx, float ry, int c) {
		int w = S(rx * 2), h = S(ry * 2);
		g.setColor(c);
		g.fillArc(X(x) - w / 2, Y(y) - h / 2, w, h, 0, 360);
	}

	/** Upper half of an ellipse (domes). */
	static void dome(float x, float y, float rx, float ry, int c) {
		int w = S(rx * 2), h = S(ry * 2);
		g.setColor(c);
		g.fillArc(X(x) - w / 2, Y(y) - h / 2, w, h, 0, 180);
	}

	static void ring(float x, float y, float r, int c) {
		int d = S(r * 2);
		g.setColor(c);
		g.drawArc(X(x) - d / 2, Y(y) - d / 2, d, d, 0, 360);
	}

	/** Tapered limb with round ends. */
	static void limb(float x0, float y0, float x1, float y1, float w0, float w1, int c) {
		float dx = x1 - x0, dy = y1 - y0;
		float d = (float) Math.sqrt(dx * dx + dy * dy);
		if (d > 0.01f) {
			float nx = -dy / d, ny = dx / d;
			quad(x0 + nx * w0, y0 + ny * w0, x1 + nx * w1, y1 + ny * w1,
					x1 - nx * w1, y1 - ny * w1, x0 - nx * w0, y0 - ny * w0, c);
		}
		circ(x0, y0, w0, c);
		circ(x1, y1, w1, c);
	}

	static int mix(int a, int b, float t) {
		if (t <= 0) return a;
		if (t >= 1) return b;
		int k = (int) (t * 256);
		int r = ((a >> 16 & 255) * (256 - k) + (b >> 16 & 255) * k) >> 8;
		int gg = ((a >> 8 & 255) * (256 - k) + (b >> 8 & 255) * k) >> 8;
		int bb = ((a & 255) * (256 - k) + (b & 255) * k) >> 8;
		return r << 16 | gg << 8 | bb;
	}

	/** Translucent image from an area painted on a key colour. */
	static Image keyed(Image m, int key) {
		int w = m.getWidth(), h = m.getHeight();
		int[] px = new int[w * h];
		m.getRGB(px, 0, w, 0, 0, w, h);
		for (int i = 0; i < px.length; i++) {
			px[i] = (px[i] & 0xFFFFFF) == key ? 0 : px[i] | 0xFF000000;
		}
		return Image.createRGBImage(px, w, h, true);
	}

	/** Soft disc; soft=true fades to the rim (glow), otherwise flat with a bright rim. */
	static Image disc(int r, int rgb, int fill, int rim, boolean soft) {
		int s = r * 2;
		int[] px = new int[s * s];
		for (int y = 0; y < s; y++) {
			for (int x = 0; x < s; x++) {
				int dx = 2 * x + 1 - s, dy = 2 * y + 1 - s;
				int d = (dx * dx + dy * dy) / 4;
				int a = 0;
				if (d < r * r) {
					a = soft ? fill * (r * r - d) / (r * r) * (r * r - d) / (r * r)
							: d >= (r - 2) * (r - 2) ? rim : fill;
				}
				px[y * s + x] = a << 24 | rgb;
			}
		}
		return Image.createRGBImage(px, s, s, true);
	}

	private static Image shadeImg;
	private static int shadeKey;

	/** Darken or tint an area of the screen. */
	static void shade(int x, int y, int w, int h, int argb) {
		if (shadeImg == null || shadeKey != argb) {
			int[] px = new int[32 * 32];
			for (int i = 0; i < px.length; i++) {
				px[i] = argb;
			}
			shadeImg = Image.createRGBImage(px, 32, 32, true);
			shadeKey = argb;
		}
		g.setClip(x, y, w, h);
		for (int yy = y; yy < y + h; yy += 32) {
			for (int xx = x; xx < x + w; xx += 32) {
				g.drawImage(shadeImg, xx, yy, 20);
			}
		}
		g.setClip(0, 0, W, H);
	}

	// ------------------------------------------------------------------
	// Pixel font, 5 columns per character, bit 0 = top row, ASCII 32..126
	// ------------------------------------------------------------------
	private static final String F =
			"000000000000005F00000007000700147F147F14242A7F2A12231308646236495620500005030000001C2241000041221C00"
			+ "2A1C7F1C2A08083E0808005030000008080808080060600000201008040"
			+ "23E5149453E00427F400072494949462141494D331814127F1027454545393C4A49493141211109073649494936464949291E"
			+ "00001400000040340000000814224114141414140041221408020159090"
			+ "63E415D594E7C1211127C7F494949363E414141227F4141413E7F494949417F090909013E415173227F0808087F00417F4100"
			+ "2040413F017F081422417F404040407F021C027F7F0408107F3E4141413E7F090909063E4151215E7F09192946264949493203017F0103"
			+ "3F4040403F1F2040201F3F4038403F63140814630304780403615949"
			+ "4D43007F4141410204081020004141417F04020102044040404040000307080020545478407F2844443838444444283844"
			+ "44287F385454541800087E090218A4A49C787F0804047800447D4000204040"
			+ "3D007F1028440000417F40007C047804787C080404783844444438FC1824241818242418FC7C0804040848545454240404"
			+ "3F44243C4040207C1C2040201C3C4030403C44281028444C9090907C4464544C44000836410000007700000041360800"
			+ "0201020402";
	private static final int SLOTS = 28;
	private static final int[] key = new int[SLOTS];
	private static final int[] use = new int[SLOTS];
	private static final Image[][] glyph = new Image[SLOTS][];
	private static int tick;
	private static final byte[] col = new byte[95 * 5];
	private static final byte[] first = new byte[95];
	private static final byte[] wid = new byte[95];

	static {
		for (int i = 0; i < col.length; i++) {
			col[i] = (byte) Integer.parseInt(F.substring(i * 2, i * 2 + 2), 16);
		}
		for (int c = 0; c < 95; c++) {
			int a = 0, b = 4;
			while (a < 4 && col[c * 5 + a] == 0) a++;
			while (b > a && col[c * 5 + b] == 0) b--;
			first[c] = (byte) a;
			wid[c] = (byte) (c == 0 ? 3 : b - a + 1);
		}
	}

	static int textW(String s, int sc) {
		int w = 0;
		for (int i = 0; i < s.length(); i++) {
			int c = s.charAt(i) - 32;
			if (c < 0 || c > 94) c = '?' - 32;
			w += (wid[c] + 1) * sc;
		}
		return w > 0 ? w - sc : 0;
	}

	/** al: 0 left, 1 centre, 2 right. y = top of capitals. */
	static void text(String s, int x, int y, int sc, int rgb, int al) {
		if (al != 0) {
			int w = textW(s, sc);
			x -= al == 1 ? w / 2 : w;
		}
		int k = sc << 24 | rgb & 0xFFFFFF, slot = -1, old = 0;
		tick++;
		for (int i = 0; i < SLOTS; i++) {
			if (key[i] == k) {
				slot = i;
				break;
			}
			if (use[i] < use[old]) old = i;
		}
		if (slot < 0) {
			slot = old;
			key[slot] = k;
			glyph[slot] = new Image[95];
		}
		use[slot] = tick;
		Image[] gl = glyph[slot];
		for (int i = 0; i < s.length(); i++) {
			int c = s.charAt(i) - 32;
			if (c < 0 || c > 94) c = '?' - 32;
			if (c != 0) {
				if (gl[c] == null) gl[c] = make(c, sc, rgb);
				g.drawImage(gl[c], x, y, 20);
			}
			x += (wid[c] + 1) * sc;
		}
	}

	static void textS(String s, int x, int y, int sc, int rgb, int al) {
		text(s, x + sc, y + sc, sc, 0x05070C, al);
		text(s, x, y, sc, rgb, al);
	}

	private static Image make(int c, int sc, int rgb) {
		int w = wid[c] * sc, h = 8 * sc;
		int[] px = new int[w * h];
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				int bits = col[c * 5 + first[c] + x / sc];
				if ((bits >> y / sc & 1) != 0) px[y * w + x] = 0xFF000000 | rgb;
			}
		}
		return Image.createRGBImage(px, w, h, true);
	}

	/** Word wrap; returns the lines. */
	static java.util.Vector wrap(String s, int width, int sc) {
		java.util.Vector v = new java.util.Vector();
		String line = "";
		int i = 0;
		while (i <= s.length()) {
			int j = s.indexOf(' ', i);
			if (j < 0) j = s.length();
			String word = s.substring(i, j);
			String t = line.length() == 0 ? word : line + " " + word;
			if (line.length() > 0 && textW(t, sc) > width) {
				v.addElement(line);
				line = word;
			} else {
				line = t;
			}
			i = j + 1;
		}
		if (line.length() > 0) v.addElement(line);
		return v;
	}
}
