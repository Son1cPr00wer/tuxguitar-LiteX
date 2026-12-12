package app.tuxguitar.editor.action.measure;

import app.tuxguitar.util.TGContext;

public class TGTransposeMeasureOctaveDownAction extends TGTransposeMeasureOctaveAction {

	public static final String NAME = "action.measure.transpose-octave-down";

	public TGTransposeMeasureOctaveDownAction(TGContext context) {
		super(context, NAME);
	}

	protected int getTransposition(){
		return -OCTAVE;
	}
}
