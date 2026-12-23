import javax.microedition.rms.RecordStore;

/** Progress in the phone's record store. */
final class Save {
	static int open = 0, shards = 0, hp = 0, dmg = 0, line = 0, ending = 0, best = 0;

	static void load() {
		try {
			RecordStore s = RecordStore.openRecordStore("lochin", true);
			if (s.getNumRecords() > 0) {
				byte[] b = s.getRecord(1);
				if (b.length >= 10 && b[0] == 1) {
					open = b[1];
					shards = (b[2] & 255) << 8 | b[3] & 255;
					hp = b[4];
					dmg = b[5];
					line = b[6];
					ending = b[7];
					Snd.sfx = b[8] != 0;
					Snd.music = b[9] != 0;
				}
			}
			s.closeRecordStore();
		} catch (Throwable t) {
			// start fresh
		}
	}

	static void store() {
		try {
			if (shards > 60000) shards = 60000;
			byte[] b = {1, (byte) open, (byte) (shards >> 8), (byte) shards, (byte) hp, (byte) dmg, (byte) line, (byte) ending,
					(byte) (Snd.sfx ? 1 : 0), (byte) (Snd.music ? 1 : 0)};
			RecordStore s = RecordStore.openRecordStore("lochin", true);
			if (s.getNumRecords() == 0) s.addRecord(b, 0, b.length);
			else s.setRecord(1, b, 0, b.length);
			s.closeRecordStore();
		} catch (Throwable t) {
			// play on without saving
		}
	}
}
