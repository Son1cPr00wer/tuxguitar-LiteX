package app.tuxguitar.editor.action.measure;

import java.util.List;

import app.tuxguitar.action.TGActionContext;
import app.tuxguitar.document.TGDocumentContextAttributes;
import app.tuxguitar.editor.action.TGActionBase;
import app.tuxguitar.song.models.TGBeat;
import app.tuxguitar.song.models.TGChord;
import app.tuxguitar.song.models.TGMeasure;
import app.tuxguitar.song.models.TGNote;
import app.tuxguitar.song.models.TGString;
import app.tuxguitar.song.models.TGTrack;
import app.tuxguitar.song.models.TGVoice;
import app.tuxguitar.util.TGContext;

public abstract class TGTransposeMeasureOctaveAction extends TGActionBase {

	public static final int OCTAVE = 12;

	// When transposing one octave up, try to keep the current string,
	// but only while the resulting fret does not exceed this limit.
	public static final int MAX_FRET_ON_STRING = 12;

	// When transposing one octave down, try to keep the current string,
	// but only while the resulting fret is not lower than this limit.
	public static final int MIN_FRET_ON_STRING = 2;

	public TGTransposeMeasureOctaveAction(TGContext context, String name) {
		super(context, name);
	}

	protected abstract int getTransposition();

	protected void processAction(TGActionContext context){
		TGMeasure measure = (TGMeasure) context.getAttribute(TGDocumentContextAttributes.ATTRIBUTE_MEASURE);
		if( measure == null || measure.countBeats() == 0 ){
			return;
		}
		TGTrack track = measure.getTrack();
		if( track == null || track.getStrings() == null || track.getStrings().isEmpty() ){
			return;
		}

		List<TGString> strings = track.getStrings();
		int transposition = this.getTransposition();
		int maxFret = track.getMaxFret();
		boolean changed = false;

		for( int b = 0 ; b < measure.countBeats() ; b ++ ){
			TGBeat beat = measure.getBeat( b );
			if( beat == null ){
				continue;
			}
			for( int v = 0 ; v < beat.countVoices() ; v ++ ){
				TGVoice voice = beat.getVoice( v );
				if( voice == null || voice.countNotes() == 0 ){
					continue;
				}
				List<TGNote> notes = voice.getNotes();
				for( int n = 0 ; n < notes.size() ; n ++ ){
					TGNote note = notes.get( n );
					if( this.transposeNote( note, strings, transposition, maxFret ) ){
						changed = true;
					}
				}
			}
			if( beat.isChordBeat() ){
				if( this.transposeChord( beat.getChord(), strings, transposition, maxFret ) ){
					changed = true;
				}
			}
		}

		if( changed ){
			context.setAttribute(ATTRIBUTE_SUCCESS, Boolean.TRUE);
		}
	}

	private boolean transposeNote(TGNote note, List<TGString> strings, int transposition, int maxFret){
		int stringIndex = this.indexOfString( strings, note.getString() );
		if( stringIndex < 0 ){
			return false;
		}
		int targetValue = ( strings.get( stringIndex ).getValue() + note.getValue() + transposition );
		int[] position = this.findPosition( targetValue, strings, stringIndex, transposition, maxFret );
		if( position == null ){
			return false;
		}
		note.setString( strings.get( position[0] ).getNumber() );
		note.setValue( position[1] );
		return true;
	}

	private boolean transposeChord(TGChord chord, List<TGString> strings, int transposition, int maxFret){
		if( chord == null ){
			return false;
		}
		int count = Math.min( chord.countStrings(), strings.size() );
		int[] frets = new int[ count ];
		for( int i = 0 ; i < count ; i ++ ){
			frets[i] = chord.getFretValue( i );
		}

		int[][] positions = new int[ count ][];
		boolean[] used = new boolean[ count ];
		boolean changed = false;

		for( int i = 0 ; i < count ; i ++ ){
			if( frets[i] < 0 ){
				continue;
			}
			int targetValue = ( strings.get( i ).getValue() + frets[i] + transposition );
			positions[i] = this.findPosition( targetValue, strings, i, transposition, maxFret );
			if( positions[i] != null ){
				changed = true;
			}
		}
		if( !changed ){
			return false;
		}

		for( int i = 0 ; i < count ; i ++ ){
			chord.addFretValue( i, -1 );
		}
		for( int i = 0 ; i < count ; i ++ ){
			int[] position = positions[i];
			if( position == null || used[ position[0] ] ){
				continue;
			}
			used[ position[0] ] = true;
			chord.addFretValue( position[0], position[1] );
		}
		chord.setFirstFret( -1 );
		chord.setName( "" );
		return true;
	}

	/**
	 * Finds the string and fret for an absolute note value.
	 * First it tries to stay on the current string (respecting the comfortable
	 * fret limits), then it searches in the requested direction (higher strings
	 * when going up, lower strings when going down) and at last it accepts any
	 * valid position inside the instrument fret range.
	 */
	private int[] findPosition(int targetValue, List<TGString> strings, int stringIndex, int transposition, int maxFret){
		int softMin = ( transposition > 0 ? 0 : MIN_FRET_ON_STRING );
		int softMax = ( transposition > 0 ? MAX_FRET_ON_STRING : maxFret );
		if( softMin > maxFret ){
			softMin = 0;
		}
		if( softMax > maxFret ){
			softMax = maxFret;
		}

		int step = ( transposition > 0 ? -1 : 1 );
		int[] position = this.findPosition( targetValue, strings, stringIndex, step, softMin, softMax );
		if( position == null ){
			position = this.findPosition( targetValue, strings, stringIndex, step, 0, maxFret );
		}
		if( position == null ){
			position = this.findPosition( targetValue, strings, stringIndex, -step, 0, maxFret );
		}
		return position;
	}

	private int[] findPosition(int targetValue, List<TGString> strings, int stringIndex, int step, int minFret, int maxFret){
		for( int i = stringIndex ; i >= 0 && i < strings.size() ; i += step ){
			int fret = ( targetValue - strings.get( i ).getValue() );
			if( fret >= minFret && fret <= maxFret ){
				return new int[] { i, fret };
			}
		}
		return null;
	}

	private int indexOfString(List<TGString> strings, int number){
		for( int i = 0 ; i < strings.size() ; i ++ ){
			if( strings.get( i ).getNumber() == number ){
				return i;
			}
		}
		return -1;
	}
}
