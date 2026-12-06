package app.tuxguitar.app.view.toolbar.main;

/**
 * Flow layout used by the main tool bar.
 *
 * Controls are placed from left to right, and are wrapped onto a new line when the
 * available width is not big enough anymore, the same way the application main menu
 * (File/Edit/View/Composition/...) behaves when the window is made narrower.
 *
 * The layout extends {@link UITableLayout}, so that tool bar items can keep on using
 * it to declare their own layout attributes, but the placement of the controls is
 * computed here: the rows and columns of the table layout are not used.
 */

import java.util.ArrayList;
import java.util.List;

import app.tuxguitar.ui.layout.UITableLayout;
import app.tuxguitar.ui.resource.UIRectangle;
import app.tuxguitar.ui.resource.UISize;
import app.tuxguitar.ui.widget.UIControl;
import app.tuxguitar.ui.widget.UILayoutContainer;

public class TGMainToolBarFlowLayout extends UITableLayout {

	/**
	 * Elastic space located between the tool bar areas. It takes no place when the
	 * areas have to be wrapped, and expands when there is room available.
	 */
	public static final Object GLUE = new Object();

	private List<Object> entries;
	private float availableWidth;

	public TGMainToolBarFlowLayout() {
		super(0f);
		this.entries = new ArrayList<Object>();
		this.set(UITableLayout.MARGIN, 0f);
	}

	public void addControls(int area, List<UIControl> controls) {
		if (controls.isEmpty()) {
			return;
		}
		if (!this.entries.isEmpty() && area != TGMainToolBar.LEFT_AREA) {
			this.entries.add(GLUE);
		}
		for (UIControl control : controls) {
			this.entries.add(control);
		}
	}

	public void clearControls() {
		this.entries.clear();
	}

	/**
	 * Width the tool bar is allowed to use. It has to be known before the controls
	 * are actually placed, since the packed size must take the wrapped lines into
	 * account.
	 */
	public void setAvailableWidth(float availableWidth) {
		this.availableWidth = (availableWidth > 0f ? availableWidth : 0f);
	}

	public float getAvailableWidth() {
		return this.availableWidth;
	}

	public UISize getComputedPackedSize(UILayoutContainer container) {
		float availableWidth = this.computeAvailableWidth(container);
		List<FlowRow> rows = this.computeRows(container, availableWidth);

		float marginTop = this.getMarginTop();
		float marginBottom = this.getMarginBottom();
		float marginLeft = this.getMarginLeft();
		float marginRight = this.getMarginRight();

		float packedWidth = marginLeft + marginRight;
		float packedHeight = marginTop + marginBottom;

		for (FlowRow row : rows) {
			packedWidth = Math.max(packedWidth, marginLeft + row.getTotalWidth() + marginRight);
			packedHeight += row.getTotalHeight();
		}

		// the toolBar must never ask for more than what is available: otherwise it would
		// be wider than the window and would never be wrapped
		if (availableWidth > 0f) {
			packedWidth = Math.min(packedWidth, availableWidth);
		}

		return new UISize(packedWidth, packedHeight);
	}

	public void setBounds(UILayoutContainer container, UIRectangle bounds) {
		float marginTop = this.getMarginTop();
		float marginBottom = this.getMarginBottom();
		float marginLeft = this.getMarginLeft();
		float marginRight = this.getMarginRight();

		// The panel can be stretched wider than the window by its parent column (which is
		// as wide as the editor below). The width available for the items must therefore
		// be computed the very same way it is when the packed size is computed: from the
		// parent client area, never from the (possibly stretched) bounds of the panel.
		float availableWidth = this.computeAvailableWidth(container);
		List<FlowRow> rows = this.computeRows(container, availableWidth);

		float contentHeight = bounds.getHeight() - (marginTop + marginBottom);
		float totalRowHeight = 0f;
		for (FlowRow row : rows) {
			totalRowHeight += row.getTotalHeight();
		}

		float y = bounds.getPosition().getY() + marginTop;
		if (contentHeight > totalRowHeight) {
			y += ((contentHeight - totalRowHeight) / 2f);
		}

		// The elastic separators between the toolBar areas are only meaningful when
		// everything fits on a single line (they center the transport and push the right
		// area to the end). Once the toolBar is wrapped on several lines, they are
		// disabled: the items are then packed from left to right, the same way the main
		// menu items are.
		boolean singleLine = (rows.size() <= 1);

		for (FlowRow row : rows) {
			float extraWidth = 0f;
			int glueCount = (singleLine ? row.getExpandableGlueCount() : 0);
			float freeWidth = availableWidth - row.getTotalWidth();

			if (glueCount > 0 && freeWidth > 0f) {
				extraWidth = (freeWidth / glueCount);
			}

			float x = bounds.getPosition().getX() + marginLeft;
			for (int i = 0; i < row.getRowSize(); i++) {
				Object entry = row.getEntry(i);

				if (GLUE.equals(entry)) {
					x += extraWidth;
					continue;
				}

				UIControl control = (UIControl) entry;
				float cellWidth = row.getWidth(i);
				float cellHeight = row.getHeight(i);

				float controlMarginLeft = this.getMarginLeft(control);
				float controlMarginRight = this.getMarginRight(control);
				float controlMarginTop = this.getMarginTop(control);
				float controlMarginBottom = this.getMarginBottom(control);

				UIRectangle controlBounds = new UIRectangle();
				controlBounds.getPosition().setX(x + controlMarginLeft);
				controlBounds.getPosition().setY(y + controlMarginTop + ((row.getTotalHeight() - cellHeight) / 2f));
				controlBounds.getSize().setWidth(cellWidth - (controlMarginLeft + controlMarginRight));
				controlBounds.getSize().setHeight(cellHeight - (controlMarginTop + controlMarginBottom));

				control.setBounds(controlBounds);

				x += cellWidth;
			}

			y += row.getTotalHeight();
		}
	}

	/**
	 * The bounds of the toolBar panel can be wider than the window (when the controls
	 * are not wrapped yet), so the width of the parent container is preferred here.
	 */
	private float computeAvailableWidth(UILayoutContainer container) {
		if (this.availableWidth > 0f) {
			return this.availableWidth;
		}
		float width = 0f;
		UIControl parent = container.getParent();
		if (parent instanceof UILayoutContainer) {
			width = ((UILayoutContainer) parent).getChildArea().getWidth();
		}
		if (width <= 0f) {
			width = container.getBounds().getWidth();
		}
		width -= (this.getMarginLeft() + this.getMarginRight());
		return (width > 0f ? width : 0f);
	}

	private List<FlowRow> computeRows(UILayoutContainer container, float availableWidth) {
		List<FlowRow> rows = new ArrayList<FlowRow>();
		FlowRow row = new FlowRow();

		for (Object entry : this.entries) {
			if (GLUE.equals(entry)) {
				row.add(entry, 0f, 0f);
				continue;
			}

			UIControl control = (UIControl) entry;
			if (control.isDisposed() || !control.isVisible()) {
				continue;
			}

			// the natural size is always recomputed, so that the controls get their
			// initial size back when the window is made wider again
			control.computePackedSize(null, null);

			UISize controlSize = this.getPreferredControlSize(control);
			float cellWidth = this.getMarginLeft(control) + controlSize.getWidth() + this.getMarginRight(control);
			float cellHeight = this.getMarginTop(control) + controlSize.getHeight() + this.getMarginBottom(control);

			if (availableWidth > 0f && row.getControlCount() > 0 && (row.getTotalWidth() + cellWidth) > availableWidth) {
				rows.add(row);
				row = new FlowRow();
			}

			// the control is too wide even on a dedicated line: let it compute its own
			// wrapped size (a tool bar having the SWT.WRAP style takes advantage of it)
			if (availableWidth > 0f && row.getControlCount() == 0 && cellWidth > availableWidth) {
				float fixedWidth = (availableWidth - (this.getMarginLeft(control) + this.getMarginRight(control)));
				control.computePackedSize(fixedWidth, null);

				controlSize = this.getPreferredControlSize(control);
				cellWidth = this.getMarginLeft(control) + controlSize.getWidth() + this.getMarginRight(control);
				cellHeight = this.getMarginTop(control) + controlSize.getHeight() + this.getMarginBottom(control);
			}

			row.add(entry, cellWidth, cellHeight);
		}

		if (row.getRowSize() > 0) {
			rows.add(row);
		}
		if (rows.isEmpty()) {
			rows.add(new FlowRow());
		}

		return rows;
	}

	private float getMarginTop() {
		return this.get(UITableLayout.MARGIN_TOP, this.get(UITableLayout.MARGIN, DEFAULT_GLOBAL_MARGIN));
	}

	private float getMarginBottom() {
		return this.get(UITableLayout.MARGIN_BOTTOM, this.get(UITableLayout.MARGIN, DEFAULT_GLOBAL_MARGIN));
	}

	private float getMarginLeft() {
		return this.get(UITableLayout.MARGIN_LEFT, this.get(UITableLayout.MARGIN, DEFAULT_GLOBAL_MARGIN));
	}

	private float getMarginRight() {
		return this.get(UITableLayout.MARGIN_RIGHT, this.get(UITableLayout.MARGIN, DEFAULT_GLOBAL_MARGIN));
	}

	// The gaps between toolbar buttons are 0 — the icon design already includes its own
	// spacing, so extra margins would only add visual clutter.
	private float getMarginTop(UIControl control) {
		return this.get(control, UITableLayout.MARGIN_TOP, 0f);
	}

	private float getMarginBottom(UIControl control) {
		return this.get(control, UITableLayout.MARGIN_BOTTOM, 0f);
	}

	private float getMarginLeft(UIControl control) {
		return this.get(control, UITableLayout.MARGIN_LEFT, 0f);
	}

	private float getMarginRight(UIControl control) {
		return this.get(control, UITableLayout.MARGIN_RIGHT, 0f);
	}

	private class FlowRow {

		private List<Object> row;
		private List<Float> widths;
		private List<Float> heights;
		private float totalWidth;
		private float totalHeight;

		private FlowRow() {
			this.row = new ArrayList<Object>();
			this.widths = new ArrayList<Float>();
			this.heights = new ArrayList<Float>();
		}

		private void add(Object entry, float width, float height) {
			this.row.add(entry);
			this.widths.add(width);
			this.heights.add(height);
			this.totalWidth += width;
			this.totalHeight = Math.max(this.totalHeight, height);
		}

		private int getRowSize() {
			return this.row.size();
		}

		private Object getEntry(int index) {
			return this.row.get(index);
		}

		private float getWidth(int index) {
			return this.widths.get(index);
		}

		private float getHeight(int index) {
			return this.heights.get(index);
		}

		private int getControlCount() {
			int count = 0;
			for (Object entry : this.row) {
				if (!GLUE.equals(entry)) {
					count++;
				}
			}
			return count;
		}

		/**
		 * A glue located at the beginning or at the end of a line has nothing to
		 * expand against, so it is not counted.
		 */
		private int getExpandableGlueCount() {
			int count = 0;
			for (int i = 1; i < (this.row.size() - 1); i++) {
				if (GLUE.equals(this.row.get(i))) {
					count++;
				}
			}
			return count;
		}

		private float getTotalWidth() {
			return this.totalWidth;
		}

		private float getTotalHeight() {
			return this.totalHeight;
		}
	}
}
