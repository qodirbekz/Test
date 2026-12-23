import java.io.*;
import javax.sound.midi.*;
import javax.sound.sampled.*;

/** The generated WAV and MIDI data must be valid files. */
public class SoundTest {
	public static void main(String[] a) throws Exception {
		for (int i = 0; i < Snd.N; i++) {
			byte[] b = Snd.wav(i);
			AudioInputStream s = AudioSystem.getAudioInputStream(new ByteArrayInputStream(b));
			int clip = 0, peak = 0;
			for (int k = 44; k < b.length; k++) { int v = Math.abs((b[k] & 255) - 128); peak = Math.max(peak, v); if (v >= 127) clip++; }
			System.out.printf("wav %d %d frames peak %d clipped %d%n", i, s.getFrameLength(), peak, clip);
		}
		for (int i = 0; i < 3; i++) {
			byte[] b = Snd.midi(i);
			Sequence q = MidiSystem.getSequence(new ByteArrayInputStream(b));
			int on = 0, open = 0, max = 0;
			Track t = q.getTracks()[0];
			for (int k = 0; k < t.size(); k++) if (t.get(k).getMessage() instanceof ShortMessage m && m.getChannel() != 9) {
				if (m.getCommand() == ShortMessage.NOTE_ON) { on++; open++; } else if (m.getCommand() == ShortMessage.NOTE_OFF) open--;
				max = Math.max(max, open);
			}
			System.out.printf("midi %d %d bytes %.1f s, notes %d, max together %d, left open %d%n", i, b.length, q.getMicrosecondLength() / 1e6, on, max, open);
		}
	}
}
