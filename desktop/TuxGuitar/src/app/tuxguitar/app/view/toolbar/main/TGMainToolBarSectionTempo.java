package app.tuxguitar.app.view.toolbar.main;
/**
 * Tempo indicator
 * defined as a section, not a toolBar item, because it hosts a consistent set of several controls (icon + label)
 *
 * The icon and the label are placed in a dedicated panel, so that the tempo indicator is
 * handled as a single unit by the toolBar flow layout: it is wrapped onto a new line as a
 * whole, its parts are never split between two lines.
 */

import app.tuxguitar.app.TuxGuitar;
import app.tuxguitar.app.action.impl.composition.TGOpenTempoDialogAction;
import app.tuxguitar.app.system.icons.TGIconManager;
import app.tuxguitar.app.ui.TGApplication;
import app.tuxguitar.app.view.component.tab.TablatureEditor;
import app.tuxguitar.editor.action.TGActionProcessor;
import app.tuxguitar.editor.event.TGRedrawEvent;
import app.tuxguitar.editor.util.TGSyncProcessLocked;
import app.tuxguitar.event.TGEvent;
import app.tuxguitar.event.TGEventListener;
import app.tuxguitar.player.base.MidiPlayer;
import app.tuxguitar.song.models.TGTempo;
import app.tuxguitar.ui.UIFactory;
import app.tuxguitar.ui.event.UIDisposeEvent;
import app.tuxguitar.ui.event.UIDisposeListener;
import app.tuxguitar.ui.event.UIMouseDownListener;
import app.tuxguitar.ui.event.UIMouseEvent;
import app.tuxguitar.ui.layout.UITableLayout;
import app.tuxguitar.ui.widget.UIImageView;
import app.tuxguitar.ui.widget.UILabel;
import app.tuxguitar.ui.widget.UIPanel;
import app.tuxguitar.util.TGContext;

public class TGMainToolBarSectionTempo extends TGMainToolBarSection implements TGEventListener {

	private UIPanel tempoPanel;
	private UIImageView tempoImage;
	private UILabel tempoLabel;
	private TGSyncProcessLocked redrawProcess;
	private int currentTempoBase;
	private boolean currentTempoDotted;
	private int currentTempoValue;
	private UIPanel parentPanel;
	private int tempoStringLength = 0;

	public TGMainToolBarSectionTempo(TGContext context, UIPanel parentPanel) {
		super(context);
		UIFactory uiFactory = TGApplication.getInstance(this.getContext()).getFactory();

		this.parentPanel = parentPanel;

		// all the tempo controls belong to this dedicated panel: the toolBar flow layout
		// only sees one control, and wraps it as a whole
		this.tempoPanel = uiFactory.createPanel(parentPanel, false);
		UITableLayout tempoPanelLayout = new UITableLayout(0f);
		tempoPanelLayout.set(UITableLayout.IGNORE_INVISIBLE, true);
		this.tempoPanel.setLayout(tempoPanelLayout);
		this.controls.add(this.tempoPanel);

		this.tempoImage = uiFactory.createImageView(this.tempoPanel);
		tempoPanelLayout.set(this.tempoImage, 1, 1, UITableLayout.ALIGN_LEFT, UITableLayout.ALIGN_CENTER, false, true);

		this.tempoLabel = uiFactory.createLabel(this.tempoPanel);
		tempoPanelLayout.set(this.tempoLabel, 1, 2, UITableLayout.ALIGN_LEFT, UITableLayout.ALIGN_CENTER, false, true);
		this.tempoLabel.addMouseDownListener(new UIMouseDownListener() {
			@Override
			public void onMouseDown(UIMouseEvent event) {
				new TGActionProcessor(TGMainToolBarSectionTempo.this.getContext(), TGOpenTempoDialogAction.NAME)
						.process();
			}
		});
		this.tempoImage.addDisposeListener(new UIDisposeListener() {
			@Override
			public void onDispose(UIDisposeEvent event) {
				TuxGuitar.getInstance().getEditorManager().removeRedrawListener(TGMainToolBarSectionTempo.this);
			}
		});

		this.loadIcons();
		this.createSyncProcesses();
		this.appendListeners();
	}

	/**
	 * The tempo panel has to be laid out whenever the icon or the text size changes, so
	 * that the toolBar takes the new width into account.
	 */
	private void layoutTempo() {
		this.tempoPanel.layout();
		this.parentPanel.layout();
	}

	private void createSyncProcesses() {
		this.redrawProcess = new TGSyncProcessLocked(getContext(), new Runnable() {
			public void run() {
				TGMainToolBarSectionTempo.this.updateItems();
			}
		});
	}

	private void appendListeners() {
		TuxGuitar.getInstance().getEditorManager().addRedrawListener(this);
	}

	@Override
	public void processEvent(final TGEvent event) {
		if (TGRedrawEvent.EVENT_TYPE.equals(event.getEventType())) {
			int type = ((Integer) event.getAttribute(TGRedrawEvent.PROPERTY_REDRAW_MODE)).intValue();
			if (type == TGRedrawEvent.PLAYING_THREAD || type == TGRedrawEvent.PLAYING_NEW_BEAT) {
				this.redrawProcess.process();
			}
		}
	}

	@Override
	// called when skin changes
	public void loadIcons() {
		this.updateTempoIcon();
	}

	private void updateTempoIcon() {
		if (this.currentTempoBase != 0) {
			this.tempoImage.setImage(TuxGuitar.getInstance().getIconManager().getDuration(this.currentTempoBase,
					this.currentTempoDotted));
		} else {
			// still load an icon, to make sure layout is ok (it will be refreshed after)
			this.tempoImage.setImage(TGIconManager.getInstance(getContext()).getImageByName(TGIconManager.QUARTER));
		}
	}

	@Override
	public void loadProperties() {
		if (this.currentTempoValue != 0) {
			this.updateTempoLabel("= " + String.valueOf(this.currentTempoValue));
		} else {
			this.updateTempoLabel("= 120");
		}
	}

	@Override
	public void updateItems() {
		TGTempo tempo;
		int tempoPercent = 100;

		MidiPlayer midiPlayer = MidiPlayer.getInstance(getContext());
		if ((midiPlayer.isRunning() && (midiPlayer.getCurrentTempo() != null))) {
			tempo = midiPlayer.getCurrentTempo();
			tempoPercent = midiPlayer.getMode().getCurrentPercent();
			this.tempoLabel.setIgnoreEvents(true);
		} else {
			tempo = TablatureEditor.getInstance(getContext()).getTablature().getCaret().getMeasure().getTempo();
			this.tempoLabel.setIgnoreEvents(false);
		}
		if ((tempo.getBase() != this.currentTempoBase) || (tempo.isDotted() != this.currentTempoDotted)) {
			this.currentTempoBase = tempo.getBase();
			this.currentTempoDotted = tempo.isDotted();
			this.updateTempoIcon();
			this.layoutTempo();
		}
		int tempoValue = tempo.getRawValue() * tempoPercent / 100;
		if (tempoValue != this.currentTempoValue) {
			this.currentTempoValue = tempoValue;
			this.updateTempoLabel("= " + String.valueOf(this.currentTempoValue));
		}
	}

	private void updateTempoLabel(String newTempoString) {
		this.tempoLabel.setText(newTempoString);
		if (newTempoString.length() > this.tempoStringLength) {
			this.layoutTempo();
		}
		this.tempoStringLength = newTempoString.length();
	}

	@Override
	public void addToolBarItem(TGMainToolBarItemConfig toolBarItemConfig) {
		// nothing to do, content of this section is not configurable
	}
}
