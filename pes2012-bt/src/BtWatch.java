import javax.microedition.io.Connection;

/**
 * Closes a connection if the handshake does not finish in time, which makes a
 * blocked read on it fail instead of hanging forever.
 */
final class BtWatch extends Thread {
	private final Connection conn;
	private final long timeout;
	private boolean done;
	private boolean fired;

	BtWatch(Connection conn, long timeout) {
		this.conn = conn;
		this.timeout = timeout;
	}

	public void run() {
		synchronized (this) {
			long end = System.currentTimeMillis() + timeout;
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
		BtNet.closeQuiet(conn);
	}

	/** Stops the timer. Returns false if the timeout already fired. */
	synchronized boolean finish() {
		done = true;
		notifyAll();
		return !fired;
	}
}
