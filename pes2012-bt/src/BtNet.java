import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Vector;

import javax.bluetooth.DeviceClass;
import javax.bluetooth.DiscoveryAgent;
import javax.bluetooth.DiscoveryListener;
import javax.bluetooth.LocalDevice;
import javax.bluetooth.RemoteDevice;
import javax.bluetooth.ServiceRecord;
import javax.bluetooth.UUID;
import javax.microedition.io.Connection;
import javax.microedition.io.Connector;
import javax.microedition.io.StreamConnection;
import javax.microedition.io.StreamConnectionNotifier;

/**
 * Replacement for the game's Bluetooth class "f".
 *
 * After compiling, build.sh renames this class to "f" and renames the public
 * members to the obfuscated names the game calls (see build/Remap.java), so
 * the rest of the game does not need to change.
 *
 * Differences from the original:
 *  - RFCOMM (btspp://) instead of L2CAP (btl2cap://). J2ME Loader on Android
 *    supports btspp in every version; btl2cap is missing or slow in many.
 *    Packets are framed as [length byte][payload] and written in one call.
 *  - A short handshake confirms both sides run this game before play starts,
 *    so a failed or wrong connection is detected instead of hanging.
 *  - Time limits on inquiry and service search. MediaTek phones (Tecno,
 *    Infinix, itel) often never report "inquiry finished", which froze the
 *    original on "searching".
 *  - Direct connection to the selected phone by UUID (works on J2ME Loader
 *    even when Android's service search returns stale data), with retries.
 *  - Paired phones are also listed, so pairing works when the host phone
 *    is not visible.
 *  - A queue of received packets instead of one slot, and an 8 s stall
 *    tolerance instead of 2 s, so short Bluetooth hiccups do not end a match.
 *  - It no longer refuses to start when the phone reports "not discoverable"
 *    (Android does this right after Bluetooth is switched on).
 */
public final class BtNet extends Thread implements DiscoveryListener {

	// ---- members the game reads (renamed by build/Remap.java) ----
	/** Running instance or null. Renamed to static field f.a:Lf; */
	static BtNet inst;
	/** Names of found phones, shown in the list screen. Renamed to f.a:[Ljava/lang/String; */
	String[] devNames;

	// ---- states the game understands ----
	private static final int ST_ERROR = 0;
	private static final int ST_INIT = 1;
	private static final int ST_WAIT_CLIENT = 2;
	private static final int ST_INQUIRY = 3;
	private static final int ST_SEARCH = 4;
	private static final int ST_CONNECTING = 5;
	private static final int ST_SERVER_OK = 6;
	private static final int ST_LIST = 7;
	private static final int ST_CLIENT_OK = 8;

	private static final int MODE_SERVER = 0;
	private static final int MODE_LIST = 2;

	private static final int GIAC = 0x9E8B33;
	private static final int MAJOR_PHONE = 0x200;

	private static final long INQUIRY_TIMEOUT = 25000L;
	private static final long SEARCH_TIMEOUT = 15000L;
	private static final long HANDSHAKE_TIMEOUT = 10000L;
	private static final long RECV_TIMEOUT = 8000L;
	private static final int CONNECT_TRIES = 3;

	private static final byte[] HELLO_C = {(byte) 'P', (byte) 'E', (byte) 'S', (byte) 'C', 12, 2};
	private static final byte[] HELLO_S = {(byte) 'P', (byte) 'E', (byte) 'S', (byte) 'S', 12, 2};

	private static final int QSIZE = 64;

	private final String uuidStr;
	private final int mode;
	private volatile int state;
	private volatile boolean closed;

	private DiscoveryAgent agent;
	private int localMajor;
	private final Vector found = new Vector();
	private final Vector records = new Vector();
	private volatile boolean inquiryDone;
	private volatile boolean searchDone;
	private volatile int transId = -1;

	private StreamConnectionNotifier notifier;
	private StreamConnection conn;
	private InputStream in;
	private OutputStream out;
	private final Object sendLock = new Object();
	private final Object waitLock = new Object();

	private final Object qLock = new Object();
	private final byte[][] queue = new byte[QSIZE][];
	private int qHead;
	private int qCount;
	private volatile boolean dead;

	private BtNet(String uuid, int mode) {
		this.uuidStr = uuid;
		this.mode = mode;
		this.state = ST_INIT;
	}

	// =====================================================================
	// API called by the game
	// =====================================================================

	/** f.a(String,int,boolean)Z - start. Returns true on failure. */
	public static final boolean apiStart(String uuid, int mode, boolean unused) {
		if (inst != null || uuid == null || mode < 0 || mode > 2) {
			return true;
		}
		try {
			new UUID(uuid, false);
		} catch (Throwable t) {
			return true;
		}
		BtNet n = new BtNet(uuid, mode);
		inst = n;
		n.start();
		return false;
	}

	/** f.a()I - current state. */
	public static final int apiState() {
		BtNet n = inst;
		return n == null ? ST_ERROR : n.state;
	}

	/** f.a(I)Z - pick a phone from the list. Returns true on failure. */
	public static final boolean apiSelect(int index) {
		BtNet n = inst;
		if (n == null || n.state != ST_LIST) {
			return true;
		}
		synchronized (n.found) {
			if (index >= 0 && index < n.found.size()) {
				Object d = n.found.elementAt(index);
				n.found.removeAllElements();
				n.found.addElement(d);
			}
		}
		synchronized (n.waitLock) {
			n.state = ST_INIT;
			n.waitLock.notifyAll();
		}
		return false;
	}

	/** f.a([B)Z - send a packet. Returns true on failure. */
	public static final boolean apiSend(byte[] data) {
		BtNet n = inst;
		if (data == null || n == null || n.out == null || n.dead) {
			return true;
		}
		try {
			n.writeFrame(data, data.length);
			return false;
		} catch (Throwable t) {
			n.markDead();
			return true;
		}
	}

	/** f.b([B)Z - receive a packet (waits). Returns true on failure. */
	public static final boolean apiRecv(byte[] buf) {
		BtNet n = inst;
		if (buf == null || n == null || n.in == null) {
			return true;
		}
		byte[] p;
		synchronized (n.qLock) {
			long end = System.currentTimeMillis() + RECV_TIMEOUT;
			while (n.qCount == 0) {
				if (n.dead || n.closed) {
					return true;
				}
				long left = end - System.currentTimeMillis();
				if (left <= 0) {
					return true;
				}
				try {
					n.qLock.wait(left);
				} catch (InterruptedException e) {
					// keep waiting
				}
			}
			p = n.queue[n.qHead];
			n.queue[n.qHead] = null;
			n.qHead = (n.qHead + 1) % QSIZE;
			n.qCount--;
			n.qLock.notifyAll();
		}
		int len = p.length < buf.length ? p.length : buf.length;
		System.arraycopy(p, 0, buf, 0, len);
		return false;
	}

	/** f.a()Z - a packet is waiting. */
	public static final boolean apiReady() {
		BtNet n = inst;
		if (n == null) {
			return false;
		}
		synchronized (n.qLock) {
			return n.qCount > 0;
		}
	}

	/** f.a()V - stop and disconnect. */
	public static final void apiClose() {
		BtNet n = inst;
		if (n == null) {
			return;
		}
		inst = null;
		n.shutdown();
	}

	// =====================================================================
	// Worker thread
	// =====================================================================

	public final void run() {
		boolean ok = false;
		try {
			ok = (mode == MODE_SERVER) ? runServer() : runClient();
		} catch (Throwable t) {
			ok = false;
		}
		if (!ok || closed) {
			if (!closed) {
				closeLink();
			}
			state = ST_ERROR;
			return;
		}
		try {
			setPriority(Thread.MAX_PRIORITY);
		} catch (Throwable t) {
			// ignore
		}
		readLoop();
		if (!closed) {
			state = ST_ERROR;
		}
	}

	private boolean runServer() throws IOException {
		LocalDevice ld = LocalDevice.getLocalDevice();
		try {
			ld.setDiscoverable(GIAC);
		} catch (Throwable t) {
			// the host can still be reached by paired phones
		}
		state = ST_WAIT_CLIENT;
		notifier = (StreamConnectionNotifier) Connector.open(cat3("btspp://localhost:", uuidStr,
				";name=KONAMI;authenticate=false;authorize=false;encrypt=false;master=false"));
		while (!closed) {
			StreamConnection c;
			try {
				c = notifier.acceptAndOpen();
			} catch (IOException e) {
				if (closed) {
					return false;
				}
				sleepMs(300);
				continue;
			}
			if (closed) {
				closeQuiet(c);
				return false;
			}
			if (attach(c, false)) {
				break;
			}
		}
		closeQuiet(notifier);
		notifier = null;
		if (closed) {
			return false;
		}
		state = ST_SERVER_OK;
		return true;
	}

	private boolean runClient() throws IOException {
		LocalDevice ld = LocalDevice.getLocalDevice();
		try {
			ld.setDiscoverable(0);
		} catch (Throwable t) {
			// ignore
		}
		agent = ld.getDiscoveryAgent();
		try {
			localMajor = ld.getDeviceClass().getMajorDeviceClass();
		} catch (Throwable t) {
			localMajor = MAJOR_PHONE;
		}

		state = ST_INQUIRY;
		doInquiry();
		if (closed) {
			return false;
		}

		// Paired phones: always in list mode, in auto mode only when nothing was found.
		if (mode == MODE_LIST || found.size() == 0) {
			addKnown(1); // PREKNOWN
		}
		if (found.size() == 0) {
			addKnown(0); // CACHED
		}

		if (mode == MODE_LIST) {
			int n = found.size();
			String[] names = new String[n];
			for (int i = 0; i < n; i++) {
				RemoteDevice d = (RemoteDevice) found.elementAt(i);
				String s = null;
				try {
					s = d.getFriendlyName(false);
				} catch (Throwable t) {
					s = null;
				}
				if (s == null || s.length() == 0) {
					try {
						s = d.getBluetoothAddress();
					} catch (Throwable t) {
						s = "?";
					}
				}
				names[i] = s;
			}
			devNames = names;
			synchronized (waitLock) {
				state = ST_LIST;
				while (state == ST_LIST && !closed) {
					try {
						waitLock.wait(2000L);
					} catch (InterruptedException e) {
						// ignore
					}
				}
			}
			if (closed) {
				return false;
			}
		}

		Vector targets = new Vector();
		synchronized (found) {
			for (int i = 0; i < found.size(); i++) {
				targets.addElement(found.elementAt(i));
			}
		}
		for (int i = 0; i < targets.size() && !closed; i++) {
			RemoteDevice d = (RemoteDevice) targets.elementAt(i);
			if (connectDevice(d)) {
				state = ST_CLIENT_OK;
				return true;
			}
		}
		return false;
	}

	private void doInquiry() {
		inquiryDone = false;
		boolean started;
		try {
			started = agent.startInquiry(GIAC, this);
		} catch (Throwable t) {
			started = false;
		}
		if (!started) {
			return;
		}
		long end = System.currentTimeMillis() + INQUIRY_TIMEOUT;
		synchronized (waitLock) {
			while (!inquiryDone && !closed) {
				long left = end - System.currentTimeMillis();
				if (left <= 0) {
					break;
				}
				try {
					waitLock.wait(left);
				} catch (InterruptedException e) {
					// ignore
				}
			}
		}
		if (!inquiryDone) {
			try {
				agent.cancelInquiry(this);
			} catch (Throwable t) {
				// ignore
			}
			// give the radio a moment to leave inquiry before connecting
			sleepMs(800);
		}
	}

	private void addKnown(int option) {
		try {
			RemoteDevice[] list = agent.retrieveDevices(option);
			if (list == null) {
				return;
			}
			synchronized (found) {
				for (int i = 0; i < list.length; i++) {
					if (list[i] != null && !found.contains(list[i])) {
						found.addElement(list[i]);
					}
				}
			}
		} catch (Throwable t) {
			// not supported
		}
	}

	private boolean connectDevice(RemoteDevice d) {
		String addr;
		try {
			addr = d.getBluetoothAddress();
		} catch (Throwable t) {
			addr = null;
		}

		// 1) Direct connection by UUID. Works on J2ME Loader (Android does its
		//    own service lookup); real phones reject this URL immediately.
		if (addr != null) {
			state = ST_CONNECTING;
			StringBuffer sb = new StringBuffer("btspp://");
			sb.append(addr).append(':').append(uuidStr);
			sb.append(";authenticate=false;encrypt=false;master=false");
			// Auto mode tries every nearby phone, so do not linger on each one.
			if (tryUrl(sb.toString(), mode == MODE_LIST ? CONNECT_TRIES : 1)) {
				return true;
			}
		}
		if (closed) {
			return false;
		}

		// 2) Standard JSR-82 service search.
		state = ST_SEARCH;
		records.removeAllElements();
		searchDone = false;
		try {
			UUID[] set = new UUID[] {new UUID(0x0100L), new UUID(uuidStr, false)};
			transId = agent.searchServices(null, set, d, this);
		} catch (Throwable t) {
			transId = -1;
			return false;
		}
		long end = System.currentTimeMillis() + SEARCH_TIMEOUT;
		synchronized (waitLock) {
			while (!searchDone && !closed) {
				long left = end - System.currentTimeMillis();
				if (left <= 0) {
					break;
				}
				try {
					waitLock.wait(left);
				} catch (InterruptedException e) {
					// ignore
				}
			}
		}
		if (!searchDone) {
			try {
				agent.cancelServiceSearch(transId);
			} catch (Throwable t) {
				// ignore
			}
		}
		transId = -1;
		state = ST_CONNECTING;
		for (int i = 0; i < records.size() && !closed; i++) {
			String url;
			try {
				url = ((ServiceRecord) records.elementAt(i)).getConnectionURL(0, false);
			} catch (Throwable t) {
				continue;
			}
			if (url == null || !url.startsWith("btspp://") || contains(url, "skipAfterWrite=true")) {
				continue;
			}
			if (tryUrl(url, CONNECT_TRIES)) {
				return true;
			}
		}
		return false;
	}

	private boolean tryUrl(String url, int tries) {
		for (int i = 0; i < tries && !closed; i++) {
			Connection c;
			try {
				c = Connector.open(url);
			} catch (IllegalArgumentException e) {
				return false; // URL not supported here, retrying will not help
			} catch (Throwable t) {
				sleepMs(500);
				continue;
			}
			if (!(c instanceof StreamConnection)) {
				closeQuiet(c);
				return false;
			}
			if (attach((StreamConnection) c, true)) {
				return true;
			}
			if (i + 1 < tries) {
				sleepMs(500);
			}
		}
		return false;
	}

	/** Open streams and run the handshake. Closes the connection on failure. */
	private boolean attach(StreamConnection c, boolean client) {
		InputStream i = null;
		OutputStream o = null;
		BtWatch w = new BtWatch(c, HANDSHAKE_TIMEOUT);
		w.start();
		try {
			i = c.openInputStream();
			o = c.openOutputStream();
			in = i;
			out = o;
			byte[] buf = new byte[255];
			if (client) {
				writeFrame(HELLO_C, HELLO_C.length);
				int n = readFrame(buf);
				if (!same(buf, n, HELLO_S)) {
					throw new IOException();
				}
			} else {
				int n = readFrame(buf);
				if (!same(buf, n, HELLO_C)) {
					throw new IOException();
				}
				writeFrame(HELLO_S, HELLO_S.length);
			}
			if (!w.finish()) {
				throw new IOException();
			}
			conn = c;
			return true;
		} catch (Throwable t) {
			w.finish();
			in = null;
			out = null;
			closeQuiet(i);
			closeQuiet(o);
			closeQuiet(c);
			return false;
		}
	}

	private void readLoop() {
		byte[] buf = new byte[255];
		try {
			while (!closed) {
				int n = readFrame(buf);
				byte[] p = new byte[n];
				System.arraycopy(buf, 0, p, 0, n);
				synchronized (qLock) {
					while (qCount == QSIZE && !closed) {
						try {
							qLock.wait(1000L);
						} catch (InterruptedException e) {
							// ignore
						}
					}
					if (closed) {
						break;
					}
					queue[(qHead + qCount) % QSIZE] = p;
					qCount++;
					qLock.notifyAll();
				}
			}
		} catch (Throwable t) {
			// link lost
		}
		markDead();
	}

	// =====================================================================
	// Framing: [length 0..255][payload]
	// =====================================================================

	private void writeFrame(byte[] data, int len) throws IOException {
		if (len > 255) {
			len = 255;
		}
		byte[] f = new byte[len + 1];
		f[0] = (byte) len;
		System.arraycopy(data, 0, f, 1, len);
		OutputStream o = out;
		if (o == null) {
			throw new IOException();
		}
		synchronized (sendLock) {
			o.write(f, 0, f.length);
			o.flush();
		}
	}

	private int readFrame(byte[] buf) throws IOException {
		InputStream i = in;
		if (i == null) {
			throw new IOException();
		}
		int len = i.read();
		if (len < 0) {
			throw new IOException();
		}
		int got = 0;
		while (got < len) {
			int r = i.read(buf, got, len - got);
			if (r < 0) {
				throw new IOException();
			}
			got += r;
		}
		return len;
	}

	// =====================================================================
	// DiscoveryListener
	// =====================================================================

	public final void deviceDiscovered(RemoteDevice d, DeviceClass c) {
		int major = MAJOR_PHONE;
		try {
			major = c.getMajorDeviceClass();
		} catch (Throwable t) {
			// keep phone
		}
		if (major != localMajor && major != MAJOR_PHONE) {
			return;
		}
		synchronized (found) {
			if (!found.contains(d)) {
				found.addElement(d);
			}
		}
	}

	public final void inquiryCompleted(int type) {
		synchronized (waitLock) {
			inquiryDone = true;
			waitLock.notifyAll();
		}
	}

	public final void servicesDiscovered(int id, ServiceRecord[] list) {
		if (list == null) {
			return;
		}
		for (int i = 0; i < list.length; i++) {
			if (list[i] != null) {
				records.addElement(list[i]);
			}
		}
	}

	public final void serviceSearchCompleted(int id, int resp) {
		synchronized (waitLock) {
			searchDone = true;
			waitLock.notifyAll();
		}
	}

	// =====================================================================
	// Helpers
	// =====================================================================

	private void markDead() {
		dead = true;
		synchronized (qLock) {
			qLock.notifyAll();
		}
	}

	private void shutdown() {
		closed = true;
		markDead();
		DiscoveryAgent a = agent;
		if (a != null) {
			try {
				if (transId != -1) {
					a.cancelServiceSearch(transId);
				} else if (!inquiryDone && state == ST_INQUIRY) {
					a.cancelInquiry(this);
				}
			} catch (Throwable t) {
				// ignore
			}
		}
		closeLink();
		synchronized (waitLock) {
			waitLock.notifyAll();
		}
		state = ST_ERROR;
	}

	private void closeLink() {
		closeQuiet(in);
		closeQuiet(out);
		closeQuiet(conn);
		closeQuiet(notifier);
		conn = null;
		notifier = null;
	}

	static void closeQuiet(Object o) {
		if (o == null) {
			return;
		}
		try {
			if (o instanceof Connection) {
				((Connection) o).close();
			} else if (o instanceof InputStream) {
				((InputStream) o).close();
			} else if (o instanceof OutputStream) {
				((OutputStream) o).close();
			}
		} catch (Throwable t) {
			// ignore
		}
	}

	private static void sleepMs(long ms) {
		try {
			Thread.sleep(ms);
		} catch (Throwable t) {
			// ignore
		}
	}

	private static boolean same(byte[] buf, int n, byte[] ref) {
		if (n != ref.length) {
			return false;
		}
		for (int i = 0; i < n; i++) {
			if (buf[i] != ref[i]) {
				return false;
			}
		}
		return true;
	}

	private static boolean contains(String s, String part) {
		int n = s.length() - part.length();
		for (int i = 0; i <= n; i++) {
			if (s.startsWith(part, i)) {
				return true;
			}
		}
		return false;
	}

	private static String cat3(String a, String b, String c) {
		StringBuffer sb = new StringBuffer(a);
		sb.append(b);
		sb.append(c);
		return sb.toString();
	}
}
