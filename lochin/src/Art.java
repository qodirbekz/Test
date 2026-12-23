import java.util.Hashtable;

import javax.microedition.lcdui.Image;

/** Pictures: loads the atlases, turns and scales sprites in memory and keeps the results. */
final class Art {
	static final int NORMAL = 0, FAR = 1, WHITE = 2, RED = 3;
	private static final int STEPS = 64, FILES = 7;
	private static final int[][] pix = new int[FILES][];
	private static final int[] pw = new int[FILES];
	private static Image[] img = new Image[Atlas.N * 4 * STEPS];
	private static short[] ox = new short[Atlas.N * 4 * STEPS], oy = new short[Atlas.N * 4 * STEPS];
	private static Hashtable box = new Hashtable();
	private static float z;
	private static final float TURN = 6.2831855f;

	private Art() {
	}

	static Image load(String n) {
		try {
			return Image.createImage("/" + n);
		} catch (Exception e) {
			throw new RuntimeException(n);
		}
	}

	private static int[] file(int f) {
		if (pix[f] == null) {
			Image m = load("c" + f + ".png");
			int w = m.getWidth(), h = m.getHeight();
			int[] p = new int[w * h];
			m.getRGB(p, 0, w, 0, 0, w, h);
			pw[f] = w;
			pix[f] = p;
		}
		return pix[f];
	}

	/** Forget everything made for another screen size. */
	static void size() {
		if (z == Gfx.z) return;
		z = Gfx.z;
		for (int i = 0; i < img.length; i++) img[i] = null;
		box.clear();
	}

	static float len(int id) {
		return Atlas.GEO[id * 5 + 3];
	}

	/** Own direction of a part: 0 = down, positive = forward. */
	static float own(int id) {
		return Atlas.GEO[id * 5 + 2];
	}

	/** Sprite with its joint at a world point. a = turn towards the front, dir -1 = mirrored. */
	static void spr(int id, float x, float y, float a, int dir, int var) {
		int st = (int) (a / TURN * STEPS + 1024.5f) & STEPS - 1;
		int k = (id * 4 + var) * STEPS + st;
		Image m = img[k];
		if (m == null) m = turn(id, var, st, k);
		int w = m.getWidth(), h = m.getHeight(), X = Gfx.X(x), Y = Gfx.Y(y) - oy[k];
		X -= dir > 0 ? ox[k] : w - ox[k];
		if (X >= Gfx.W || Y >= Gfx.H || X + w <= 0 || Y + h <= 0) return;
		if (dir > 0) Gfx.g.drawImage(m, X, Y, 20);
		else Gfx.g.drawRegion(m, 0, 0, w, h, 2, X, Y, 20);
	}

	private static Image turn(int id, int var, int st, int k) {
		float t = st * TURN / STEPS, c = (float) Math.cos(t), s = (float) Math.sin(t);
		float q = z / Atlas.GEO[id * 5 + 4], jx = Atlas.GEO[id * 5], jy = Atlas.GEO[id * 5 + 1];
		int w = Atlas.BOX[id * 5 + 3], h = Atlas.BOX[id * 5 + 4];
		float x0 = 1e6f, y0 = 1e6f, x1 = -1e6f, y1 = -1e6f;
		for (int i = 0; i < 4; i++) {
			float u = ((i & 1) == 0 ? 0 : w) - jx, v = (i < 2 ? 0 : h) - jy;
			float X = (u * c + v * s) * q, Y = (v * c - u * s) * q;
			x0 = Math.min(x0, X);
			x1 = Math.max(x1, X);
			y0 = Math.min(y0, Y);
			y1 = Math.max(y1, Y);
		}
		int lx = (int) Math.floor(x0) - 1, ly = (int) Math.floor(y0) - 1;
		int nw = (int) Math.ceil(x1) + 1 - lx, nh = (int) Math.ceil(y1) + 1 - ly;
		ox[k] = (short) -lx;
		oy[k] = (short) -ly;
		img[k] = make(id, var, nw, nh, lx, ly, c / q, -s / q, s / q, c / q, jx, jy);
		return img[k];
	}

	/** Samples the atlas on a 3 x 3 grid inside every pixel; source = (X, Y) * matrix + joint. */
	private static Image make(int id, int var, int nw, int nh, float lx, float ly, float a, float b, float c, float d, float jx, float jy) {
		int f = Atlas.BOX[id * 5];
		int[] src = file(f);
		int sw = pw[f], bx = Atlas.BOX[id * 5 + 1], by = Atlas.BOX[id * 5 + 2], w = Atlas.BOX[id * 5 + 3], h = Atlas.BOX[id * 5 + 4];
		int[] out = new int[nw * nh];
		for (int y = 0; y < nh; y++) {
			for (int x = 0; x < nw; x++) {
				int A = 0, R = 0, G = 0, B = 0;
				for (int i = 0; i < 9; i++) {
					float X = lx + x + (i % 3 * 2 + 1) / 6f, Y = ly + y + (i / 3 * 2 + 1) / 6f;
					float u = X * a + Y * b + jx, v = X * c + Y * d + jy;
					if (u < 0 || v < 0 || u >= w || v >= h) continue;
					int p = src[(by + (int) v) * sw + bx + (int) u], al = p >>> 24;
					A += al;
					R += (p >> 16 & 255) * al;
					G += (p >> 8 & 255) * al;
					B += (p & 255) * al;
				}
				if (A < 40) continue;
				int rgb = R / A << 16 | G / A << 8 | B / A;
				if (var == FAR) rgb = Gfx.mix(rgb, 0x05070F, 0.45f);
				else if (var == WHITE) rgb = Gfx.mix(rgb, 0xFFFFFF, 0.65f);
				else if (var == RED) rgb = Gfx.mix(rgb, 0xFF5A5A, 0.55f);
				A = A / 9;
				out[y * nw + x] = (A > 250 ? 255 : A) << 24 | rgb;
			}
		}
		return Image.createRGBImage(out, nw, nh, true);
	}

	/** Sprite stretched to an exact size in pixels. */
	static Image box(int id, int w, int h) {
		if (w < 1) w = 1;
		if (h < 1) h = 1;
		Integer k = new Integer(id << 24 | w << 12 | h);
		Image m = (Image) box.get(k);
		if (m == null) {
			m = make(id, 0, w, h, 0, 0, (float) Atlas.BOX[id * 5 + 3] / w, 0, 0, (float) Atlas.BOX[id * 5 + 4] / h, 0, 0);
			box.put(k, m);
		}
		return m;
	}

	/** Part of a picture (sx, sy, sw, sh) scaled to w x h pixels. */
	static int[] scale(Image m, float sx, float sy, float sw, float sh, int w, int h) {
		int iw = m.getWidth(), ih = m.getHeight();
		int[] p = new int[iw * ih];
		m.getRGB(p, 0, iw, 0, 0, iw, ih);
		while (sw / w > 1.5f && sh / h > 1.5f) { // halve first, so no detail is skipped
			int nw = iw / 2, nh = ih / 2;
			int[] q = new int[nw * nh];
			for (int y = 0; y < nh; y++) {
				for (int x = 0; x < nw; x++) {
					int i = y * 2 * iw + x * 2;
					q[y * nw + x] = avg(avg(p[i], p[i + 1]), avg(p[i + iw], p[i + iw + 1]));
				}
			}
			p = q;
			iw = nw;
			ih = nh;
			sx /= 2;
			sy /= 2;
			sw /= 2;
			sh /= 2;
		}
		int[] out = new int[w * h];
		int fx = (int) (sw / w * 256), x0 = (int) ((sx + sw / w / 2 - 0.5f) * 256);
		for (int y = 0; y < h; y++) {
			int v = (int) ((sy + (y + 0.5f) * sh / h - 0.5f) * 256);
			if (v < 0) v = 0;
			int r = v >> 8, b = v & 255;
			if (r >= ih - 1) {
				r = ih - 1;
				b = 0;
			}
			int r0 = r * iw, r1 = b == 0 ? r0 : r0 + iw, u = x0;
			for (int x = 0; x < w; x++, u += fx) {
				int q = u < 0 ? 0 : u, c = q >> 8, a = q & 255;
				if (c >= iw - 1) {
					c = iw - 1;
					a = 0;
				}
				int n = a == 0 ? c : c + 1;
				out[y * w + x] = lerp(lerp(p[r0 + c], p[r0 + n], a), lerp(p[r1 + c], p[r1 + n], a), b);
			}
		}
		return out;
	}

	private static int avg(int a, int b) {
		return (a >>> 1 & 0x7F7F7F7F) + (b >>> 1 & 0x7F7F7F7F) + (a & b & 0x01010101);
	}

	private static int lerp(int a, int b, int t) {
		int s = 256 - t;
		return ((a >>> 8 & 0xFF00FF) * s + (b >>> 8 & 0xFF00FF) * t & 0xFF00FF00) | (((a & 0xFF00FF) * s + (b & 0xFF00FF) * t) >>> 8 & 0xFF00FF);
	}

	// ------------------------------------------------------------------
	// Full screen pictures
	// ------------------------------------------------------------------
	private static Image shown;
	private static String name;
	private static int nw, nh;

	/** Fills the screen; a wider picture glides from side to side. focus 0..1 fixes it instead (-1 = glide). */
	static void picture(String n, float focus, int t) {
		int W = Gfx.W, H = Gfx.H;
		if (!n.equals(name) || nw != W || nh != H) {
			shown = null;
			Image m = load(n);
			float q = Math.max((float) W / m.getWidth(), (float) H / m.getHeight());
			if (focus < 0) q *= 1.06f;
			int w = (int) (m.getWidth() * q + 0.5f), h = (int) (m.getHeight() * q + 0.5f);
			shown = Image.createRGBImage(scale(m, 0, 0, m.getWidth(), m.getHeight(), w, h), w, h, false);
			name = n;
			nw = W;
			nh = H;
		}
		float k = focus >= 0 ? focus : 0.5f - 0.5f * (float) Math.cos(t * (shown.getWidth() > W * 3 / 2 ? 0.012 : 0.009));
		Gfx.g.setClip(0, 0, W, H);
		Gfx.g.drawImage(shown, -(int) ((shown.getWidth() - W) * k), -(shown.getHeight() - H) / 2, 20);
	}

	/** Frees the last full screen picture. */
	static void free() {
		shown = null;
		name = null;
	}
}
