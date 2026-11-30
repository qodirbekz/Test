import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import javax.imageio.ImageIO;

/**
 * Checks that the new jar shows the game exactly the same data as the old one:
 * same entry names, identical bytes for everything except the listed
 * changed entries, and pixel-identical images for every PNG (also the PNGs
 * inside the /i0 image pack).
 *
 * Usage: java Verify <orig.jar> <new.jar> [changed entry ...] [-dropped base name ...]
 */
public class Verify {
	static int images;

	public static void main(String[] args) throws Exception {
		ZipFile a = new ZipFile(args[0]);
		ZipFile b = new ZipFile(args[1]);
		java.util.Set<String> changed = new java.util.HashSet<>();
		java.util.Set<String> dropped = new java.util.HashSet<>();
		for (String s : Arrays.asList(args).subList(2, args.length)) {
			if (s.startsWith("-")) {
				dropped.add(s.substring(1));
			} else {
				changed.add(s);
			}
		}
		int n = 0;
		int nDropped = 0;
		for (Enumeration<? extends ZipEntry> en = a.entries(); en.hasMoreElements();) {
			ZipEntry ea = en.nextElement();
			ZipEntry eb = b.getEntry(ea.getName());
			String base = ea.getName().substring(ea.getName().lastIndexOf('/') + 1);
			if (dropped.contains(base)) {
				if (eb != null) {
					throw new RuntimeException("not dropped: " + ea.getName());
				}
				nDropped++;
				continue;
			}
			if (eb == null) {
				throw new RuntimeException("missing " + ea.getName());
			}
			byte[] da = a.getInputStream(ea).readAllBytes();
			byte[] db = b.getInputStream(eb).readAllBytes();
			n++;
			if (changed.contains(ea.getName()) || Arrays.equals(da, db)) {
				continue;
			}
			if (isPng(da)) {
				samePixels(da, db, ea.getName());
			} else if (ea.getName().equals("i0")) {
				samePack(da, db);
			} else {
				throw new RuntimeException("bytes differ: " + ea.getName());
			}
		}
		int added = b.size() - (a.size() - nDropped);
		System.out.println("OK: " + n + " entries checked, " + images + " re-encoded images pixel-identical, "
				+ nDropped + " dropped, " + added + " added");
	}

	static boolean isPng(byte[] d) {
		return d.length > 8 && (d[0] & 255) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G';
	}

	static void samePack(byte[] a, byte[] b) throws Exception {
		int pa = 0;
		int pb = 0;
		int k = 0;
		while ((a[pa] & 255) != 255) {
			int na = (a[pa] & 255) << 16 | (a[pa + 1] & 255) << 8 | (a[pa + 2] & 255);
			int nb = (b[pb] & 255) << 16 | (b[pb + 1] & 255) << 8 | (b[pb + 2] & 255);
			pa += 3;
			pb += 3;
			if ((na == 0) != (nb == 0)) {
				throw new RuntimeException("i0 entry " + k + " empty mismatch");
			}
			if (na > 0) {
				samePixels(Arrays.copyOfRange(a, pa, pa + na), Arrays.copyOfRange(b, pb, pb + nb), "i0#" + k);
			}
			pa += na;
			pb += nb;
			k++;
		}
		if ((b[pb] & 255) != 255 || pb != b.length - 1) {
			throw new RuntimeException("i0 end mismatch");
		}
	}

	static void samePixels(byte[] a, byte[] b, String name) throws Exception {
		BufferedImage ia = ImageIO.read(new ByteArrayInputStream(a));
		BufferedImage ib = ImageIO.read(new ByteArrayInputStream(b));
		if (ia.getWidth() != ib.getWidth() || ia.getHeight() != ib.getHeight()) {
			throw new RuntimeException("size differs: " + name);
		}
		int w = ia.getWidth();
		int h = ia.getHeight();
		int[] pa = ia.getRGB(0, 0, w, h, null, 0, w);
		int[] pb = ib.getRGB(0, 0, w, h, null, 0, w);
		for (int i = 0; i < pa.length; i++) {
			if (pa[i] != pb[i]) {
				throw new RuntimeException("pixels differ: " + name + " at " + (i % w) + "," + (i / w));
			}
		}
		images++;
	}
}
