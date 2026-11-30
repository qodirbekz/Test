import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Vector;

import javax.bluetooth.DiscoveryAgent;
import javax.bluetooth.DiscoveryListener;
import javax.bluetooth.RemoteDevice;
import javax.microedition.io.Connection;
import javax.microedition.io.Connector;
import javax.microedition.io.StreamConnection;

/**
 * Bluetooth helpers called from the patched game classes (build/PatchCod.java).
 *
 * The game writes every int and float separately to an unbuffered stream,
 * and J2ME Loader sends each of those writes as its own RFCOMM write: about
 * 33 small Bluetooth writes per frame of match sync, while the other phone
 * waits for them every frame. BtLink wraps the connection with buffered
 * streams: data goes out once per flush(), which the game already calls
 * after each message (about 6 writes per frame).
 */
final class BtLink implements StreamConnection {
	private static final int CONNECT_TRIES = 3;
	private static final long FIRST_DATA_MS = 6000L;

	private final StreamConnection conn;
	private BtIn in;
	private BtOut out;
	private DataInputStream din;
	private DataOutputStream dout;

	private BtLink(StreamConnection conn) {
		this.conn = conn;
	}

	/** Server side: wrap the connection returned by acceptAndOpen(). */
	static StreamConnection wrap(StreamConnection c) {
		if (c == null || c instanceof BtLink) {
			return c;
		}
		return new BtLink(c);
	}

	/**
	 * Client side, replaces Connector.open(url). J2ME Loader returns a
	 * connection even when connecting failed, so check that the link is up
	 * and try again a few times (Android often fails the first attempt).
	 * The host sends its first message (9002) as soon as it accepts, so a
	 * working link delivers data within a few seconds; that data stays
	 * buffered for the game.
	 */
	static Connection open(String url) throws IOException {
		IOException last = null;
		for (int i = 0; i < CONNECT_TRIES; i++) {
			Connection c;
			try {
				c = Connector.open(url);
			} catch (IOException e) {
				last = e;
				pause(600);
				continue;
			}
			if (!(c instanceof StreamConnection)) {
				return c;
			}
			BtLink l = new BtLink((StreamConnection) c);
			if (l.alive()) {
				return l;
			}
			try {
				l.close();
			} catch (Throwable t) {
				// ignore
			}
			pause(600);
		}
		throw last != null ? last : new IOException("Bluetooth connect failed");
	}

	private boolean alive() {
		Watch w = new Watch(conn, FIRST_DATA_MS);
		w.start();
		try {
			ensureIn();
			boolean ok = in.prefetch(); // blocks until the host's first message
			return w.finish() && ok;
		} catch (Throwable t) {
			w.finish();
			return false;
		}
	}

	/** Closes the connection if the host sends nothing in time. */
	static final class Watch extends Thread {
		private final Connection c;
		private final long ms;
		private boolean done;
		private boolean fired;

		Watch(Connection c, long ms) {
			this.c = c;
			this.ms = ms;
		}

		public void run() {
			synchronized (this) {
				long end = System.currentTimeMillis() + ms;
				while (!done) {
					long left = end - System.currentTimeMillis();
					if (left <= 0) {
						break;
					}
					try {
						wait(left);
					} catch (InterruptedException e) {
						// ignore
					}
				}
				if (done) {
					return;
				}
				fired = true;
			}
			try {
				c.close();
			} catch (Throwable t) {
				// ignore
			}
		}

		/** Stops the timer; false if it already fired. */
		synchronized boolean finish() {
			done = true;
			notifyAll();
			return !fired;
		}
	}

	private void ensureIn() throws IOException {
		if (in == null) {
			in = new BtIn(conn.openInputStream());
		}
	}

	private void ensureOut() throws IOException {
		if (out == null) {
			out = new BtOut(conn.openOutputStream());
		}
	}

	public InputStream openInputStream() throws IOException {
		ensureIn();
		return in;
	}

	public DataInputStream openDataInputStream() throws IOException {
		ensureIn();
		if (din == null) {
			din = new DataInputStream(in);
		}
		return din;
	}

	public OutputStream openOutputStream() throws IOException {
		ensureOut();
		return out;
	}

	public DataOutputStream openDataOutputStream() throws IOException {
		ensureOut();
		if (dout == null) {
			dout = new DataOutputStream(out);
		}
		return dout;
	}

	public void close() throws IOException {
		try {
			if (out != null) {
				out.flush();
			}
		} catch (Throwable t) {
			// ignore
		}
		conn.close();
	}

	// =====================================================================
	// Discovery (class av), replaces its two endless wait() calls
	// =====================================================================

	/**
	 * After startInquiry(): wait at most 25 s. MediaTek phones (Tecno,
	 * Infinix, itel) often never report the end of the inquiry. Then stop
	 * the inquiry so the service search can start, and if no phone was seen,
	 * try the paired phones.
	 */
	static void waitInquiry(Object lock, DiscoveryAgent agent, DiscoveryListener l, Vector found) {
		try {
			lock.wait(25000L);
		} catch (Throwable t) {
			// ignore
		}
		try {
			agent.cancelInquiry(l);
		} catch (Throwable t) {
			// ignore
		}
		if (found != null && found.size() == 0) {
			addKnown(agent, found, 1); // paired
			addKnown(agent, found, 0); // seen before
		}
		try {
			lock.wait(700L); // let the radio leave inquiry mode
		} catch (Throwable t) {
			// ignore
		}
	}

	/** Service search: wait at most 20 s for all phones to answer. */
	static void waitSearch(Object lock) {
		try {
			lock.wait(20000L);
		} catch (Throwable t) {
			// ignore
		}
	}

	private static void addKnown(DiscoveryAgent agent, Vector found, int option) {
		try {
			RemoteDevice[] list = agent.retrieveDevices(option);
			for (int i = 0; list != null && i < list.length; i++) {
				if (list[i] != null && !found.contains(list[i])) {
					found.addElement(list[i]);
				}
			}
		} catch (Throwable t) {
			// not supported
		}
	}

	private static void pause(long ms) {
		try {
			Thread.sleep(ms);
		} catch (Throwable t) {
			// ignore
		}
	}

	// =====================================================================
	// Buffered streams (CLDC has no BufferedInput/OutputStream)
	// =====================================================================

	static final class BtIn extends InputStream {
		final InputStream raw;
		private final byte[] buf = new byte[2048];
		private int pos;
		private int count;

		BtIn(InputStream raw) {
			this.raw = raw;
		}

		/** Waits for the first data; false at end of stream. */
		boolean prefetch() throws IOException {
			return pos < count || fill();
		}

		private boolean fill() throws IOException {
			pos = 0;
			count = 0;
			int n = raw.read(buf, 0, buf.length);
			if (n <= 0) {
				return false;
			}
			count = n;
			return true;
		}

		public int read() throws IOException {
			if (pos >= count && !fill()) {
				return -1;
			}
			return buf[pos++] & 0xFF;
		}

		public int read(byte[] b, int off, int len) throws IOException {
			if (len == 0) {
				return 0;
			}
			if (pos >= count) {
				if (len >= buf.length) {
					return raw.read(b, off, len);
				}
				if (!fill()) {
					return -1;
				}
			}
			int n = count - pos < len ? count - pos : len;
			System.arraycopy(buf, pos, b, off, n);
			pos += n;
			return n;
		}

		public int available() throws IOException {
			return (count - pos) + raw.available();
		}

		public void close() throws IOException {
			raw.close();
		}
	}

	static final class BtOut extends OutputStream {
		private final OutputStream raw;
		private final byte[] buf = new byte[2048];
		private int count;

		BtOut(OutputStream raw) {
			this.raw = raw;
		}

		public synchronized void write(int b) throws IOException {
			if (count == buf.length) {
				drain();
			}
			buf[count++] = (byte) b;
		}

		public synchronized void write(byte[] b, int off, int len) throws IOException {
			if (len >= buf.length) {
				drain();
				raw.write(b, off, len);
				return;
			}
			if (count + len > buf.length) {
				drain();
			}
			System.arraycopy(b, off, buf, count, len);
			count += len;
		}

		private void drain() throws IOException {
			if (count > 0) {
				raw.write(buf, 0, count);
				count = 0;
			}
		}

		public synchronized void flush() throws IOException {
			drain();
			raw.flush();
		}

		public void close() throws IOException {
			try {
				flush();
			} finally {
				raw.close();
			}
		}
	}
}
