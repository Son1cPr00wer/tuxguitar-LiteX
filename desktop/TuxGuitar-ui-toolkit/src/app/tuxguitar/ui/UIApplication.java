package app.tuxguitar.ui;

import java.net.URL;

import app.tuxguitar.ui.appearance.UIAppearance;
import app.tuxguitar.ui.resource.UISize;

public interface UIApplication extends UIComponent {

	UIFactory getFactory();

	UIAppearance getAppearance();

	void openUrl(URL url);

	void start(Runnable runnable);

	void runInUiThread(Runnable runnable);

	boolean isInUiThread();

	/**
	 * Size in pixels of the primary screen, or null if it cannot be determined.
	 */
	default UISize getScreenSize() {
		return null;
	}
}
