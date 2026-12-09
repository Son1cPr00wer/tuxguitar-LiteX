package app.tuxguitar.app.view.component.table;

import app.tuxguitar.song.models.TGChannel;
import app.tuxguitar.ui.UIFactory;
import app.tuxguitar.ui.event.UIMouseDownListener;
import app.tuxguitar.ui.event.UIMouseDragListener;
import app.tuxguitar.ui.event.UIMouseEvent;
import app.tuxguitar.ui.event.UIMouseUpListener;
import app.tuxguitar.ui.event.UIPaintEvent;
import app.tuxguitar.ui.event.UIPaintListener;
import app.tuxguitar.ui.layout.UITableLayout;
import app.tuxguitar.ui.menu.UIPopupMenu;
import app.tuxguitar.ui.resource.UIColor;
import app.tuxguitar.ui.resource.UIPainter;
import app.tuxguitar.ui.widget.UICanvas;
import app.tuxguitar.ui.widget.UIPanel;

/**
 * Base cell for custom-drawn sliders (volume, balance).
 * Renders itself on a UICanvas that fills the whole cell, so the slider width
 * automatically follows the column width (it never overflows the right border).
 */
public abstract class TGTableRowCanvasCell extends TGTableRowCell
                implements UIPaintListener, UIMouseDownListener, UIMouseDragListener, UIMouseUpListener {

        /** Width of the slider thumb (handle). */
        protected static final float THUMB_WIDTH = 10f;
        /** Height of the slider thumb (handle). */
        protected static final float THUMB_HEIGHT = 16f;

        protected UICanvas canvas;
        protected UIFactory uiFactory;
        private UIPopupMenu popup;
        private int draggedValue;
        private boolean dragging;
        private float dragStartX;
        private float dragOffset;

        public TGTableRowCanvasCell(TGTableRow row) {
                super(row);
                this.uiFactory = row.getTable().getUIFactory();
                UIPanel control = getControl();

                this.canvas = this.uiFactory.createCanvas(control, false);
                UITableLayout layout = getLayout();
                layout.set(this.canvas, 1, 1, UITableLayout.ALIGN_FILL, UITableLayout.ALIGN_FILL, true, true);

                this.canvas.addPaintListener(this);
                this.canvas.addMouseDownListener(this);
                this.canvas.addMouseDragListener(this);
                this.canvas.addMouseUpListener(this);
        }

        @Override
        public void setBgColor(UIColor background) {
                super.setBgColor(background);
                this.canvas.setBgColor(background);
        }

        @Override
        public void setFgColor(UIColor foreground) {
                super.setFgColor(foreground);
                this.canvas.setFgColor(foreground);
        }

        @Override
        public void setMenu(UIPopupMenu menu) {
                super.setMenu(menu);
                this.popup = menu;
                this.canvas.setPopupMenu(menu);
        }

        protected UIPopupMenu getPopupMenu() {
                return this.popup;
        }

        /**
         * Value that must be painted right now: while the user is dragging the
         * slider this is the live dragged value, otherwise the committed value.
         * Using it in paintSlider makes the thumb and fill follow the mouse
         * smoothly during a drag, not only on mouse-up.
         */
        protected int paintValue() {
                return this.dragging ? this.draggedValue : getValue();
        }

        @Override
        public void onPaint(UIPaintEvent event) {
                paintSlider(event.getPainter());
        }

        @Override
        public void onMouseDown(UIMouseEvent event) {
                if (!this.canvas.isEnabled()) {
                        return;
                }
                float width = this.canvas.getBounds().getWidth();
                float height = this.canvas.getBounds().getHeight();
                float x = event.getPosition().getX();
                float y = event.getPosition().getY();
                if (x < 0 || x > width || y < 0 || y > height) {
                        return;
                }
                this.dragging = true;
                this.dragStartX = x;

                // If the press landed on the thumb, keep the current value and
                // remember the grab offset, so the thumb does not jump. A press
                // elsewhere jumps to that position (absolute).
                float currentCenter = thumbCenterX(getValue(), width);
                if (Math.abs(x - currentCenter) <= (THUMB_WIDTH / 2f)) {
                        this.dragOffset = currentCenter - x;
                        this.draggedValue = getValue();
                } else {
                        this.dragOffset = 0f;
                        this.draggedValue = mapPositionToValue(x, width);
                }
                this.canvas.setToolTipText(getDisplayValue(this.draggedValue));
                this.canvas.redraw();
        }

        @Override
        public void onMouseDrag(UIMouseEvent event) {
                if (!this.dragging) {
                        return;
                }
                float width = this.canvas.getBounds().getWidth();
                // UIMouseDragListener reports the offset from the mouse-down
                // point, not an absolute position. Add the point where the drag
                // started, otherwise every drag is measured from x = 0 and the
                // thumb falls to the minimum value.
                float x = this.dragStartX + event.getPosition().getX() + this.dragOffset;
                int newValue = mapPositionToValue(x, width);
                if (newValue != this.draggedValue) {
                        this.draggedValue = newValue;
                        this.canvas.setToolTipText(getDisplayValue(this.draggedValue));
                        this.canvas.redraw();
                }
        }

        @Override
        public void onMouseUp(UIMouseEvent event) {
                if (!this.dragging) {
                        return;
                }
                this.dragging = false;
                doActionWhenStable(this.draggedValue);
        }

        /**
         * Horizontal centre (in pixels) of the thumb for the given raw value.
         * Both the volume and balance sliders normalise their value to 0..127,
         * so the thumb centre is simply width * (value / 127).
         */
        protected float thumbCenterX(int value, float width) {
                float ratio = Math.max(0f, Math.min(1f, value / 127f));
                return width * ratio;
        }

        // ------------------------------------------------------------------
        // Shared painting helpers
        // ------------------------------------------------------------------

        /**
         * Draws the inactive background track of the slider.
         */
        protected void paintTrack(UIPainter painter, float w, float h) {
                UIColor track = this.uiFactory.createColor(160, 160, 160);
                painter.setAlpha(255);
                painter.setBackground(track);
                painter.initPath(UIPainter.PATH_FILL);
                painter.addRectangle(0f, 0f, w, h);
                painter.closePath();
                painter.setAlpha(255);
        }

        /**
         * Interpolates the active-fill colour from green (t = 0, minimum) to
         * red (t = 1, maximum). The colour depends on the current value, not on
         * the horizontal position, so it changes smoothly as the user drags.
         */
        protected UIColor colorForRatio(UIPainter painter, float t) {
                t = Math.max(0f, Math.min(1f, t));
                int red = Math.round(t * 220f);
                int green = Math.round(200f - (t * 200f));
                return this.uiFactory.createColor(red, green, 0);
        }

        /**
         * Draws the clearly visible thumb: a 6x16 rectangle filled with #F0F0F0
         * and outlined with a 1px black border, vertically centred in the cell
         * and horizontally centred on the given position.
         */
        protected void paintThumb(UIPainter painter, float w, float h, float centerX) {
                float thumbY = (h - THUMB_HEIGHT) / 2f;
                if (thumbY < 0f) {
                        thumbY = 0f;
                }
                float thumbX = centerX - (THUMB_WIDTH / 2f);
                if (thumbX < 0f) {
                        thumbX = 0f;
                }
                if (thumbX + THUMB_WIDTH > w) {
                        thumbX = w - THUMB_WIDTH;
                }
                if (thumbX < 0f) {
                        thumbX = 0f;
                }

                UIColor face = this.uiFactory.createColor(240, 240, 240);
                UIColor border = this.uiFactory.createColor(0, 0, 0);

                // filled body
                painter.setAlpha(255);
                painter.setBackground(face);
                painter.initPath(UIPainter.PATH_FILL);
                painter.addRectangle(thumbX, thumbY, THUMB_WIDTH, THUMB_HEIGHT);
                painter.closePath();

                // 1px black outline
                painter.setForeground(border);
                painter.setLineWidth(1f);
                painter.initPath(UIPainter.PATH_DRAW);
                painter.addRectangle(thumbX, thumbY, THUMB_WIDTH, THUMB_HEIGHT);
                painter.closePath();
                painter.setLineWidth(UIPainter.THINNEST_LINE_WIDTH);
        }

        // ------------------------------------------------------------------
        // Abstract contract implemented by volume / balance cells
        // ------------------------------------------------------------------

        /**
         * Set the channel controlled by this cell. Null disables the slider.
         */
        public abstract void setChannel(TGChannel channel);

        /**
         * The channel currently controlled by this cell (may be null).
         */
        public abstract TGChannel getChannel();

        /**
         * Draw the slider (track, active fill and thumb).
         */
        protected abstract void paintSlider(UIPainter painter);

        /**
         * Map a pixel X position (0..width) to the raw channel value.
         */
        protected abstract int mapPositionToValue(float x, float width);

        /**
         * Human readable text shown in the tooltip for the given raw value.
         */
        protected abstract String getDisplayValue(int value);

        /**
         * Called when the user stops dragging the slider.
         */
        protected abstract void doActionWhenStable(int value);

        /**
         * Refresh the slider from an external raw value.
         */
        public abstract void updateValue(int value);

        /**
         * Current raw value of the slider.
         */
        public abstract int getValue();
}
