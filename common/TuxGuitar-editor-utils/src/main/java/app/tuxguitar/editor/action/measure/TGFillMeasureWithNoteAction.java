package app.tuxguitar.editor.action.measure;

import app.tuxguitar.action.TGActionContext;
import app.tuxguitar.document.TGDocumentContextAttributes;
import app.tuxguitar.editor.action.TGActionBase;
import app.tuxguitar.song.factory.TGFactory;
import app.tuxguitar.song.models.TGBeat;
import app.tuxguitar.song.models.TGMeasure;
import app.tuxguitar.song.models.TGNote;
import app.tuxguitar.song.models.TGVoice;
import app.tuxguitar.util.TGContext;

public class TGFillMeasureWithNoteAction extends TGActionBase {

	public static final String NAME = "action.measure.fill-with-note";

	public TGFillMeasureWithNoteAction(TGContext context) {
		super(context, NAME);
	}

	protected void processAction(TGActionContext context){
		TGMeasure measure = (TGMeasure) context.getAttribute(TGDocumentContextAttributes.ATTRIBUTE_MEASURE);
		TGBeat beat = (TGBeat) context.getAttribute(TGDocumentContextAttributes.ATTRIBUTE_BEAT);
		TGVoice voice = (TGVoice) context.getAttribute(TGDocumentContextAttributes.ATTRIBUTE_VOICE);
		TGNote note = (TGNote) context.getAttribute(TGDocumentContextAttributes.ATTRIBUTE_NOTE);

		if( measure == null || beat == null || measure.countBeats() == 0 ){
			return;
		}

		int voiceIndex = ( voice != null ? voice.getIndex() : 0 );
		if( note == null ){
			TGVoice beatVoice = getVoice(beat, voiceIndex);
			if( beatVoice != null && beatVoice.countNotes() > 0 ){
				note = beatVoice.getNote(0);
			}
		}
		if( note == null ){
			return;
		}
		if( voice == null && note.getVoice() != null ){
			voiceIndex = note.getVoice().getIndex();
		}

		TGFactory factory = this.getSongManager(context).getFactory();
		TGNote pattern = note.clone(factory);

		boolean filled = false;
		for( int i = 0 ; i < measure.countBeats() ; i ++ ){
			TGVoice currentVoice = getVoice(measure.getBeat(i), voiceIndex);
			if( currentVoice != null ){
				currentVoice.clearNotes();
				TGNote copy = pattern.clone(factory);
				currentVoice.addNote(copy);
				currentVoice.setEmpty(false);
				filled = true;
			}
		}

		if( filled ){
			context.setAttribute(ATTRIBUTE_SUCCESS, Boolean.TRUE);
		}
	}

	private TGVoice getVoice(TGBeat beat, int voiceIndex){
		if( beat != null && voiceIndex >= 0 && voiceIndex < beat.countVoices() ){
			return beat.getVoice(voiceIndex);
		}
		return null;
	}
}
