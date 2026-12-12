package app.tuxguitar.editor.action.measure;

import app.tuxguitar.util.TGContext;

public class TGTransposeMeasureOctaveUpAction extends TGTransposeMeasureOctaveAction {

	public static final String NAME = "action.measure.transpose-octave-up";

	public TGTransposeMeasureOctaveUpAction(TGContext context) {
		super(context, NAME);
	}

	protected int getTransposition(){
		return OCTAVE;
	}
}
