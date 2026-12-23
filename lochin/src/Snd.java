import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Random;

import javax.microedition.media.Manager;
import javax.microedition.media.Player;

/** Synthesised sound: effects are WAV samples, music is MIDI; both are computed at start. */
final class Snd implements Runnable {
	static final int JUMP = 0, LINE = 1, HIT = 2, HURT = 3, SHARD = 4, BOOM = 5, SELECT = 6, SHOT = 7, SWISH = 8,
			LAND = 9, POWER = 10, BLOCK = 11;
	static final int N = 12;
	static boolean sfx = true, music = true;

	private static final Player[] fx = new Player[N];
	private static final Player[] mus = new Player[3];
	private static int want = -1, cur = -1;
	private static int queue; // bit set of effects to start
	private static final Object lock = new Object();
	private static boolean run;

	static void init() {
		if (run) return;
		run = true;
		new Thread(new Snd()).start();
	}

	static void play(int i) {
		if (!sfx) return;
		synchronized (lock) {
			queue |= 1 << i;
			lock.notify();
		}
	}

	static void tune(int i) {
		synchronized (lock) {
			want = i;
			lock.notify();
		}
	}

	static void quit() {
		synchronized (lock) {
			run = false;
			lock.notify();
		}
	}

	public void run() {
		for (int i = 0; i < N; i++) {
			try {
				fx[i] = Manager.createPlayer(new ByteArrayInputStream(wav(i)), "audio/x-wav");
				fx[i].prefetch();
			} catch (Throwable t) {
				fx[i] = null;
			}
		}
		for (int i = 0; i < 3; i++) {
			try {
				mus[i] = Manager.createPlayer(new ByteArrayInputStream(midi(i)), "audio/midi");
				mus[i].setLoopCount(-1);
			} catch (Throwable t) {
				mus[i] = null;
			}
		}
		while (run) {
			int q;
			int m;
			synchronized (lock) {
				m = music ? want : -1;
				if (queue == 0 && m == cur) {
					try {
						lock.wait(1000);
					} catch (InterruptedException e) {
						// go on
					}
				}
				q = queue;
				queue = 0;
				m = music ? want : -1;
			}
			if (m != cur) {
				stop(cur);
				cur = m;
				if (m >= 0 && mus[m] != null) {
					try {
						mus[m].start();
					} catch (Throwable t) {
						mus[m] = null;
					}
				}
			}
			for (int i = 0; i < N; i++) {
				if ((q >> i & 1) != 0 && fx[i] != null) {
					try {
						if (fx[i].getState() == Player.STARTED) fx[i].stop();
						fx[i].setMediaTime(0);
						fx[i].start();
					} catch (Throwable t) {
						// one lost effect
					}
				}
			}
		}
		stop(cur);
	}

	private static void stop(int i) {
		if (i >= 0 && mus[i] != null) {
			try {
				mus[i].stop();
				mus[i].setMediaTime(0);
			} catch (Throwable t) {
				// ignore
			}
		}
	}

	// ---- effects ----
	private static final int RATE = 11025;
	//                                 ms  f0   f1   noise% vol  steps
	private static final int[][] FX = {
			{150, 300, 640, 0, 70, 0}, {190, 500, 1500, 12, 70, 0}, {120, 210, 70, 70, 120, 0},
			{260, 260, 70, 35, 110, 0}, {150, 990, 1480, 0, 60, 2}, {620, 110, 32, 85, 125, 0},
			{80, 660, 660, 0, 60, 0}, {150, 1200, 240, 15, 70, 0}, {90, 420, 160, 85, 45, 0},
			{70, 120, 60, 60, 60, 0}, {520, 330, 990, 0, 70, 5}, {110, 900, 760, 25, 80, 0}};

	static byte[] wav(int i) {
		int[] p = FX[i];
		int n = RATE * p[0] / 1000;
		byte[] b = new byte[44 + n];
		str(b, 0, "RIFF");
		le(b, 4, 36 + n, 4);
		str(b, 8, "WAVEfmt ");
		le(b, 16, 16, 4);
		le(b, 20, 1, 2);
		le(b, 22, 1, 2);
		le(b, 24, RATE, 4);
		le(b, 28, RATE, 4);
		le(b, 32, 1, 2);
		le(b, 34, 8, 2);
		str(b, 36, "data");
		le(b, 40, n, 4);
		Random r = new Random(i * 77 + 5);
		float ph = 0, noise = 0;
		for (int k = 0; k < n; k++) {
			float t = (float) k / n;
			float tt = p[5] > 0 ? (float) ((int) (t * p[5])) / (p[5] - 1 > 0 ? p[5] - 1 : 1) : t;
			float f = p[1] + (p[2] - p[1]) * tt;
			ph += f / RATE;
			if (ph >= 1) ph -= 1;
			float tone = ph < 0.5f ? ph * 4 - 1 : 3 - ph * 4;    // triangle
			tone = (tone + (ph < 0.35f ? 0.6f : -0.6f)) * 0.6f;  // with some square
			noise = noise * 0.45f + (r.nextFloat() * 2 - 1) * 0.55f;
			float env = k < 60 ? k / 60f : (1 - t) * (1 - t * 0.4f);
			float v = (tone * (100 - p[3]) + noise * 1.6f * p[3]) / 100f * env * p[4];
			int s = 128 + (int) v;
			b[44 + k] = (byte) (s < 0 ? 0 : s > 255 ? 255 : s);
		}
		return b;
	}

	private static void str(byte[] b, int o, String s) {
		for (int i = 0; i < s.length(); i++) b[o + i] = (byte) s.charAt(i);
	}

	private static void le(byte[] b, int o, int v, int n) {
		for (int i = 0; i < n; i++) b[o + i] = (byte) (v >> 8 * i);
	}

	// ---- music: 16 steps per bar; letters are semitones above the bar's root ----
	private static final int[] BPM = {86, 132, 152};
	private static final int[][] ROOT = {
			{45, 41, 48, 43, 45, 41, 38, 40}, {45, 45, 41, 43, 45, 48, 41, 40}, {40, 40, 43, 41, 40, 40, 38, 39}};
	private static final int[] MINOR = {1, 0, 0, 0, 1, 0, 1, 0, 1, 1, 0, 0, 1, 0, 0, 0, 1, 1, 0, 0, 1, 1, 1, 0};
	private static final String[] BASS = {"a.......h.......", "a.aa..a.a.aah.m.", "aama.aamaamaama."};
	private static final String[] ARP = {"a.c.d.e.d.c.b.c.", "a.d.c.d.a.d.e.d.", "adcdadcdaecdadcb"};
	private static final String[][] LEAD = {
			{"e.......d...c...", "c.......a.......", "d.......c...d...", "b..............."},
			{"e...d.c.e.....f.", "e...d.c.a.......", "c...c.d.e...d...", "c...b.a.b......."},
			{"f..f..e.f..f..e.", "f.e.d.c.d.......", "e..e..d.e..e..d.", "c.d.e.f.g......."}};
	private static final String[] KICK = {"................", "x...x...x...x...", "x..xx...x.x.x..."};
	private static final String[] SNARE = {"................", "....x.......x..x", "....x..x....x.xx"};
	private static final String[] HAT = {"................", "x.x.x.x.x.x.x.x.", "xxxxxxxxxxxxxxxx"};

	static byte[] midi(int t) {
		ByteArrayOutputStream o = new ByteArrayOutputStream();
		int us = 60000000 / BPM[t];
		ev(o, 0, 0xFF, 0x51, 3);
		o.write(us >> 16);
		o.write(us >> 8);
		o.write(us);
		int[] prog = t == 0 ? new int[] {32, 46, 73} : t == 1 ? new int[] {38, 81, 80} : new int[] {39, 81, 61};
		for (int c = 0; c < 3; c++) ev(o, 0, 0xC0 | c, prog[c], -1);
		int[] on = {-1, -1, -1};
		int wait = 0;
		int bars = t == 0 ? 8 : 16;
		for (int bar = 0; bar < bars; bar++) {
			int root = ROOT[t][bar & 7];
			int third = MINOR[t * 8 + (bar & 7)] == 1 ? 3 : 4;
			int[] ch = {0, third, 7, 12, 12 + third, 19, 24};
			for (int s = 0; s < 16; s++) {
				char[] c = {BASS[t].charAt(s), ARP[t].charAt(s), LEAD[t][bar & 3].charAt(s)};
				for (int k = 0; k < 3; k++) {
					if (c[k] == '.' && !(k != 2 && (s & 1) == 1)) continue;
					if (on[k] >= 0) {
						ev(o, wait, 0x80 | k, on[k], 0);
						wait = 0;
						on[k] = -1;
					}
					if (c[k] == '.') continue;
					if (k == 2 && t != 0 && bar < 4) continue; // lead joins later
					int i = c[k] - 'a';
					int note = k == 0 ? root + i - (t == 0 ? 0 : 12) : k == 1 ? root + 12 + ch[i % 7]
							: 69 + new int[] {0, 2, 3, 5, 7, 8, 10}[i % 7];
					if (note < 24) note += 12;
					ev(o, wait, 0x90 | k, note, k == 0 ? 92 : k == 1 ? 50 : 78);
					wait = 0;
					on[k] = note;
				}
				String[] dr = {KICK[t], SNARE[t], HAT[t]};
				for (int k = 0; k < 3; k++) {
					if (dr[k].charAt(s) == 'x') {
						ev(o, wait, 0x99, k == 0 ? 36 : k == 1 ? 38 : 42, k == 2 ? 48 : 96);
						wait = 0;
					}
				}
				wait += 24;
			}
		}
		for (int k = 0; k < 3; k++) {
			if (on[k] >= 0) {
				ev(o, wait, 0x80 | k, on[k], 0);
				wait = 0;
			}
		}
		ev(o, wait, 0xFF, 0x2F, 0);
		byte[] tr = o.toByteArray();
		byte[] b = new byte[22 + tr.length];
		byte[] h = {'M', 'T', 'h', 'd', 0, 0, 0, 6, 0, 0, 0, 1, 0, 96, 'M', 'T', 'r', 'k'};
		System.arraycopy(h, 0, b, 0, 18);
		for (int i = 0; i < 4; i++) b[18 + i] = (byte) (tr.length >> 24 - 8 * i);
		System.arraycopy(tr, 0, b, 22, tr.length);
		return b;
	}

	private static void ev(ByteArrayOutputStream o, int dt, int st, int a, int b) {
		if (dt > 127) o.write(dt >> 7 | 0x80);
		o.write(dt & 127);
		o.write(st);
		o.write(a);
		if (b >= 0) o.write(b);
	}
}
