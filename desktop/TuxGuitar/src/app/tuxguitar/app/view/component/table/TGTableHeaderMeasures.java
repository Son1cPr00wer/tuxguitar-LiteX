package app.tuxguitar.app.view.component.table;

import app.tuxguitar.app.action.impl.caret.TGMoveToAction;
import app.tuxguitar.app.system.icons.TGIconManager;
import app.tuxguitar.app.view.component.tab.Caret;
import app.tuxguitar.app.view.component.tab.Tablature;
import app.tuxguitar.app.view.util.TGBufferedPainterListenerLocked;
import app.tuxguitar.app.view.util.TGBufferedPainterLocked.TGBufferedPainterHandle;
import app.tuxguitar.document.TGDocumentContextAttributes;
import app.tuxguitar.editor.action.TGActionProcessor;
import app.tuxguitar.graphics.control.TGLayout;
import app.tuxguitar.graphics.control.TGResourceBuffer;
import app.tuxguitar.song.models.*;
import app.tuxguitar.ui.event.UIMouseEvent;
import app.tuxguitar.ui.resource.UIColor;
import app.tuxguitar.ui.resource.UIImage;
import app.tuxguitar.ui.resource.UIPainter;
import app.tuxguitar.ui.widget.UICanvas;

public class TGTableHeaderMeasures implements TGTableHeader, TGBufferedPainterHandle {

	private static final float MARKER_TEXT_SPACING = 3f;

	private TGTable table;
	private UICanvas canvas;
	private UIImage imgMarker;

	public TGTableHeaderMeasures(TGTable table) {
		this.table = table;
		this.canvas = this.table.getUIFactory().createCanvas(this.table.getColumnControl(), false);
		this.canvas.addPaintListener(new TGBufferedPainterListenerLocked(this.table.getContext(), this));
		this.canvas.addMouseMoveListener(this::headerMouseOver);
		this.canvas.addMouseExitListener(this::headerMouseExit);
		this.canvas.addMouseDownListener(this::headerClicked);

		this.table.appendListeners(this.canvas);
		loadIcons();
	}

	public UICanvas getControl() {
		return this.canvas;
	}

	private void headerMouseOver(UIMouseEvent event) {
		TGMeasureHeader header = getMeasureHeaderAt(event.getPosition().getX());
		if (header != null && header.hasMarker()) {
			this.canvas.setToolTipText(header.getMarker().getTitle());
		} else {
			this.canvas.setToolTipText(null);
		}
		this.canvas.redraw();
	}

	private void headerMouseExit(UIMouseEvent event) {
		this.canvas.redraw();
	}

	private void headerClicked(UIMouseEvent event) {
		if (event.getButton() == 1) {
			TGMeasureHeader header = getMeasureHeaderAt(event.getPosition().getX());
			if (header != null) {
				Tablature tablature = table.getViewer().getEditor().getTablature();
				Caret caret = tablature.getCaret();
				TGMeasure measure = caret.getTrack().getMeasure(header.getNumber() - 1);
				TGBeat beat = tablature.getSongManager().getMeasureManager().getFirstBeat(measure.getBeats());

				TGActionProcessor processor = new TGActionProcessor(table.getContext(), TGMoveToAction.NAME);
				processor.setAttribute(TGDocumentContextAttributes.ATTRIBUTE_TRACK, caret.getTrack());
				processor.setAttribute(TGDocumentContextAttributes.ATTRIBUTE_MEASURE, measure);
				processor.setAttribute(TGDocumentContextAttributes.ATTRIBUTE_BEAT, beat);
				processor.setAttribute(TGDocumentContextAttributes.ATTRIBUTE_STRING, caret.getSelectedString());
				processor.process();
			}
		}
	}

	private TGMeasureHeader getMeasureHeaderAt(float x) {
		Tablature tablature = table.getViewer().getEditor().getTablature();

		int scrollX = this.table.getViewer().getHScrollSelection();
		float cellSize = this.table.getRowHeight();

		int index = (int) Math.floor((x + scrollX) / cellSize);
		return tablature.getSongManager().getMeasureHeader(tablature.getSong(), index + 1);
	}

	public void paintControl(UIPainter painter) {
		// table might not be initialized yet
		if (!this.table.rowsAreInitialized()) {
			return;
		}

		int scrollX = this.table.getViewer().getHScrollSelection();
		float cellSize = this.table.getRowHeight();
		float width = this.canvas.getBounds().getWidth();
		Tablature tablature = this.table.getViewer().getEditor().getTablature();
		TGSong song = tablature.getSong();
		float markerMargin = 1.0f;
		float markerSize = cellSize - 2 * markerMargin;
		UIColor colorBackground = this.table.getViewer().getColorModel().getColor(TGTableColorModel.HEADER);

		painter.setLineWidth(UIPainter.THINNEST_LINE_WIDTH);
		painter.setBackground(colorBackground);
		painter.initPath(UIPainter.PATH_FILL);
		painter.setAntialias(false);
		painter.addRectangle(0, 0, width, cellSize);
		painter.closePath();

		painter.setAntialias(true);

		int count = song.countMeasureHeaders();
		int j = (int) Math.floor(scrollX / cellSize);
		TGLayout layout = tablature.getViewLayout();
		for (float x = -scrollX + j * cellSize; j < count && x < width; j++, x += cellSize) {
			TGMeasureHeader header = song.getMeasureHeader(j);
			if (header.hasMarker()) {
				paintMarker(layout, painter, header, x, cellSize, markerMargin, markerSize);
			}
		}
	}

	private void paintMarker(TGLayout layout, UIPainter painter, TGMeasureHeader header, float cellX, float cellSize, float markerMargin, float markerSize) {
		float iconX = (cellX + markerMargin);
		float textX = iconX;

		// additional check (markerSize): is there enough room to draw marker?
		if (this.imgMarker != null && markerSize > 10.0f) {
			painter.drawImage(this.imgMarker, 0, 0, this.imgMarker.getWidth(), this.imgMarker.getHeight(),
					iconX, markerMargin, markerSize, markerSize);
			textX = (iconX + markerSize + MARKER_TEXT_SPACING);
		}

		String title = getMarkerTitle(header);
		if (title == null || layout == null || layout.getResources() == null) {
			return;
		}

		layout.setMarkerStyle(painter, getMarkerColor(layout, header));

		float textY = (markerMargin + Math.max(0f, ((markerSize - painter.getFMHeight()) / 2f)));
		painter.drawString(title, textX, textY);
	}

	private String getMarkerTitle(TGMeasureHeader header) {
		TGMarker marker = header.getMarker();
		if (marker == null || marker.getTitle() == null) {
			return null;
		}
		String title = marker.getTitle().trim();
		return (title.length() > 0 ? title : null);
	}

	private UIColor getMarkerColor(TGLayout layout, TGMeasureHeader header) {
		TGColor markerColor = header.getMarker().getColor();
		TGResourceBuffer resourceBuffer = layout.getResourceBuffer();
		String resourceKey = (TGMarker.class.getName() + "-table-" + header.getNumber());
		UIColor color = resourceBuffer.getResource(resourceKey);

		if (color != null && !color.isDisposed() &&
				(color.getRed() != markerColor.getR() || color.getGreen() != markerColor.getG() || color.getBlue() != markerColor.getB())) {
			resourceBuffer.disposeResource(resourceKey);
			color = null;
		}
		if (color == null || color.isDisposed()) {
			color = this.table.getUIFactory().createColor(markerColor.getR(), markerColor.getG(), markerColor.getB());
			resourceBuffer.setResource(resourceKey, color);
		}
		return color;
	}

	public UICanvas getPaintableControl() {
		return getControl();
	}

	public void loadIcons()  {
		TGIconManager iconManager = TGIconManager.getInstance(this.table.getViewer().getContext());
		this.imgMarker = iconManager.getMarker();
	}
}
