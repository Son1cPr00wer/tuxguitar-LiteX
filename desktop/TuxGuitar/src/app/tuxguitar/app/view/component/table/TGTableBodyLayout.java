package app.tuxguitar.app.view.component.table;

import java.util.List;

import app.tuxguitar.ui.layout.UITableLayout;
import app.tuxguitar.ui.widget.UIControl;
import app.tuxguitar.ui.widget.UILayoutContainer;

public class TGTableBodyLayout extends UITableLayout {

	/**
	 * Fixed row height in pixels. At 1920x1080 this is ~1.85% of screen height,
	 * matching the task requirement. The value is kept constant so the table
	 * rows stay compact regardless of the slider widgets inside them.
	 */
	private static final float ROW_HEIGHT = 20f;

	private float rowHeight;
	private boolean initialized;

	public TGTableBodyLayout() {
		super(0f);
	}

	public void computeChildrenPackedSize(UILayoutContainer container) {
		super.computeChildrenPackedSize(container);

		this.rowHeight = ROW_HEIGHT;

		List<UIControl> controls = container.getChildren();
		this.initialized = !controls.isEmpty();

		int row = 0;
		for(UIControl control : controls) {
			this.set(control, (++row), 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true);
			this.set(control, UITableLayout.PACKED_HEIGHT, this.rowHeight);
			this.set(control, UITableLayout.MINIMUM_PACKED_HEIGHT, this.rowHeight);
			this.set(control, UITableLayout.MAXIMUM_PACKED_HEIGHT, this.rowHeight);
			this.set(control, UITableLayout.MARGIN, 0f);
			this.set(control, UITableLayout.MARGIN_TOP, 0f);
			this.set(control, UITableLayout.MARGIN_BOTTOM, 0f);
			this.computeChildPackedSize(control);
		}
	}

	public float getRowHeight() {
		return this.rowHeight;
	}

	public boolean isInitialized() {
		return initialized;
	}
}
