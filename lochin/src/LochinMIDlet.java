import javax.microedition.lcdui.Display;
import javax.microedition.midlet.MIDlet;

public class LochinMIDlet extends MIDlet {
	private View view;

	protected void startApp() {
		if (view == null) {
			Save.load();
			view = new View(this);
			Display.getDisplay(this).setCurrent(view);
			new Thread(view).start();
		}
	}

	protected void pauseApp() {
		if (view != null) view.pause();
	}

	protected void destroyApp(boolean u) {
		if (view != null) view.quit();
	}

	void exit() {
		destroyApp(true);
		notifyDestroyed();
	}
}
