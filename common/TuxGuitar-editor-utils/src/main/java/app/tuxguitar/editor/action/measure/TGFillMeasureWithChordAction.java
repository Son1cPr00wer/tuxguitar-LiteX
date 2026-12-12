package app.tuxguitar.editor.action.measure;

import java.util.ArrayList;
import java.util.List;

import app.tuxguitar.action.TGActionContext;
import app.tuxguitar.document.TGDocumentContextAttributes;
import app.tuxguitar.editor.action.TGActionBase;
import app.tuxguitar.song.factory.TGFactory;
import app.tuxguitar.song.models.TGBeat;
import app.tuxguitar.song.models.TGMeasure;
import app.tuxguitar.song.models.TGNote;
import app.tuxguitar.song.models.TGVoice;
import app.tuxguitar.util.TGContext;

public class TGFillMeasureWithChordAction extends TGActionBase {

	public static final String NAME = "action.measure.fill-with-chord";

	public TGFillMeasureWithChordAction(TGContext context) {
		super(context, NAME);
	}

	protected void processAction(TGActionContext context){
		TGMeasure measure = (TGMeasure) context.getAttribute(TGDocumentContextAttributes.ATTRIBUTE_MEASURE);
		TGBeat beat = (TGBeat) context.getAttribute(TGDocumentContextAttributes.ATTRIBUTE_BEAT);
		TGVoice voice = (TGVoice) context.getAttribute(TGDocumentContextAttributes.ATTRIBUTE_VOICE);

		if( measure == null || beat == null || measure.countBeats() == 0 ){
			return;
		}

		int voiceIndex = ( voice != null ? voice.getIndex() : 0 );
		TGVoice sourceVoice = getVoice(beat, voiceIndex);
		if( sourceVoice == null || sourceVoice.countNotes() == 0 ){
			for( int i = 0 ; ( sourceVoice == null || sourceVoice.countNotes() == 0 ) && i < beat.countVoices() ; i ++ ){
				sourceVoice = beat.getVoice(i);
			}
		}
		if( sourceVoice == null || sourceVoice.countNotes() == 0 ){
			return;
		}

		TGFactory factory = this.getSongManager(context).getFactory();
		List<TGNote> pattern = new ArrayList<TGNote>();
		for( int i = 0 ; i < sourceVoice.countNotes() ; i ++ ){
			pattern.add(sourceVoice.getNote(i).clone(factory));
		}

		boolean filled = false;
		for( int i = 0 ; i < measure.countBeats() ; i ++ ){
			TGVoice currentVoice = getVoice(measure.getBeat(i), voiceIndex);
			if( currentVoice != null ){
				currentVoice.clearNotes();
				for( TGNote patternNote : pattern ){
					currentVoice.addNote(patternNote.clone(factory));
				}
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
