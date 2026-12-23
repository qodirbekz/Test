/** Runs the bot through all chapters several times without a screen. */
public class Sim {
	public static void main(String[] a) {
		boolean ok = true;
		for (int ch = 0; ch < 5; ch++) {
			World k0 = new World(ch, 5, 1, 190);
			int[] cnt = new int[6];
			for (Object f : k0.foes) cnt[((Foe) f).type]++;
			System.out.printf("ch%d len %.0f solids %d anchors %d shards %d foes T%d G%d H%d D%d%n", ch + 1, k0.exitX, k0.ns, k0.na, k0.nsh, cnt[0], cnt[1], cnt[2], cnt[3]);
			int wins = 0;
			StringBuilder sb = new StringBuilder();
			for (int s = 0; s < 6; s++) {
				World w = new World(ch, 5 + (ch > 2 ? 2 : 0), ch > 2 ? 2 : 1, 190);
				Bot b = new Bot(w, s);
				int t = 0, retry = 0;
				float best = 0, stuckX = 0; int stuckT = 0;
				while (t < 30 * 60 * 9 && !w.won) {
					b.think();
					w.step();
					t++;
					if (w.over) { retry++; w.retry(); }
					if (Math.abs(w.x - stuckX) > 40) { stuckX = w.x; stuckT = 0; } else stuckT++;
					if (stuckT > 1500 && !w.locked) break;
				}
				if (w.won) wins++;
				sb.append(String.format("  %s %ds retry%d shards%d kills%d x=%.0f y=%.0f%n", w.won ? "win" : "LOST", t / 30, retry, w.shards, w.kills, w.x, w.y));
			}
			System.out.print(sb);
			if (wins < 6) ok = false;
		}
		System.out.println(ok ? "ALL CHAPTERS CAN BE FINISHED" : "PROBLEM");
	}
}
