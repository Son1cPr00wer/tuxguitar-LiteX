package app.tuxguitar.app.view.component.table;

import app.tuxguitar.app.TuxGuitar;
import app.tuxguitar.document.TGDocumentContextAttributes;
import app.tuxguitar.editor.action.TGActionProcessor;
import app.tuxguitar.editor.action.channel.TGUpdateChannelAction;
import app.tuxguitar.song.models.TGChannel;
import app.tuxguitar.ui.resource.UIColor;
import app.tuxguitar.ui.resource.UIPainter;

/**
 * Volume slider cell (0..127 → display 0..16).
 * - grey track
 * - active fill colour changes from green (min) to red (max)
 * - visible thumb (6x16 rectangle) positioned at the current value
 */
public class TGTableRowVolumeCell extends TGTableRowCanvasCell {

        private TGChannel channel;
        private int currentValue;

        public TGTableRowVolumeCell(TGTableRow row) {
                super(row);
                if (this.channel != null) {
                        this.currentValue = this.channel.getVolume();
                } else {
                        this.currentValue = TGChannel.DEFAULT_VOLUME;
                }
        }

        @Override
        public void setChannel(TGChannel channel) {
                this.channel = channel;
                if (channel != null) {
                        this.currentValue = channel.getVolume();
                } else {
                        this.currentValue = TGChannel.DEFAULT_VOLUME;
                }
                this.canvas.setEnabled(channel != null);
                this.canvas.redraw();
        }

        @Override
        public TGChannel getChannel() {
                return this.channel;
        }

        @Override
        protected void paintSlider(UIPainter painter) {
                float w = this.canvas.getBounds().getWidth();
                float h = this.canvas.getBounds().getHeight();

                if (this.channel == null) {
                        return;
                }

                // 1. Inactive grey track
                paintTrack(painter, w, h);

                // 2. Active fill: colour changes from green (min) to red (max).
                // paintValue() returns the live dragged value while dragging, so
                // the fill and the thumb follow the mouse smoothly.
                int value = paintValue();
                float ratio = value / 127f;
                UIColor fillColor = colorForRatio(painter, ratio);
                float fillW = w * ratio;
                if (fillW > 0f) {
                        painter.setBackground(fillColor);
                        painter.initPath(UIPainter.PATH_FILL);
                        painter.addRectangle(0f, 0f, fillW, h);
                        painter.closePath();
                }

                // 3. Thumb (6x16 rectangle) centred on the current value position
                paintThumb(painter, w, h, w * ratio);
        }

        @Override
        protected int mapPositionToValue(float x, float width) {
                float ratio = x / width;
                ratio = Math.max(0f, Math.min(1f, ratio));
                return mapFromNormalized((int) Math.round(ratio * 127f), 0, 127, TGChannel.MIN_VOLUME, TGChannel.MAX_VOLUME);
        }

        private int mapFromNormalized(int norm, int nMin, int nMax, int outMin, int outMax) {
                float ratio = (nMax != nMin) ? (float) (norm - nMin) / (nMax - nMin) : 0f;
                return outMin + (int) Math.round(ratio * (outMax - outMin));
        }

        @Override
        protected String getDisplayValue(int value) {
                int norm = Math.round((value / 127f) * 16f);
                return String.valueOf(norm);
        }

        @Override
        protected void doActionWhenStable(int value) {
                if (this.channel == null) {
                        return;
                }
                this.currentValue = value;
                short newVolume = (short) value;
                TGActionProcessor tgActionProcessor = new TGActionProcessor(TuxGuitar.getInstance().getContext(), TGUpdateChannelAction.NAME);
                tgActionProcessor.setAttribute(TGDocumentContextAttributes.ATTRIBUTE_SONG, TuxGuitar.getInstance().getDocumentManager().getSong());
                tgActionProcessor.setAttribute(TGDocumentContextAttributes.ATTRIBUTE_CHANNEL, this.channel);
                tgActionProcessor.setAttribute(TGUpdateChannelAction.ATTRIBUTE_BANK, this.channel.getBank());
                tgActionProcessor.setAttribute(TGUpdateChannelAction.ATTRIBUTE_PROGRAM, this.channel.getProgram());
                tgActionProcessor.setAttribute(TGUpdateChannelAction.ATTRIBUTE_VOLUME, newVolume);
                tgActionProcessor.setAttribute(TGUpdateChannelAction.ATTRIBUTE_BALANCE, this.channel.getBalance());
                tgActionProcessor.setAttribute(TGUpdateChannelAction.ATTRIBUTE_CHORUS, channel.getChorus());
                tgActionProcessor.setAttribute(TGUpdateChannelAction.ATTRIBUTE_REVERB, channel.getReverb());
                tgActionProcessor.setAttribute(TGUpdateChannelAction.ATTRIBUTE_PHASER, channel.getPhaser());
                tgActionProcessor.setAttribute(TGUpdateChannelAction.ATTRIBUTE_TREMOLO, channel.getTremolo());
                tgActionProcessor.setAttribute(TGUpdateChannelAction.ATTRIBUTE_NAME, channel.getName());
                tgActionProcessor.process();
        }

        @Override
        public void updateValue(int value) {
                this.currentValue = value;
                this.canvas.redraw();
        }

        @Override
        public int getValue() {
                return this.currentValue;
        }
}
