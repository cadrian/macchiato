package net.cadrian.macchiatogui.gui.action;

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;

public final class ActionInitializer {

	private ActionInitializer() {
	}

	public static void initialize(final ActionRegistry reg, final ApplicationContext context) {
		// Navigation
		for (final CursorMoveAction.Direction dir : CursorMoveAction.Direction.values()) {
			reg.register(new CursorMoveAction(dir));
		}
		for (final StaffNavigateAction.Direction dir : StaffNavigateAction.Direction.values()) {
			reg.register(new StaffNavigateAction(dir));
		}

		// Edit operations
		reg.register(new UndoAction());
		reg.register(new RedoAction());
		reg.register(new EnterNoteAction());
		reg.register(new EnterChordAction());
		reg.register(new RemoveLeftElementAction());
		reg.register(new RemoveChordNoteAction());

		// Selection
		reg.register(new SelectRightAction());
		reg.register(new SelectLeftAction());
		reg.register(new SelectRightBarAction());
		reg.register(new SelectLeftBarAction());
		reg.register(new SelectToEndAction());
		reg.register(new SelectToHomeAction());

		// Note Durations
		reg.register(new SelectNoteDurationAction(ActionId.NOTE_DURATION_WHOLE, "Whole", NoteDuration.WHOLE,
				KeyEvent.VK_1, KeyEvent.VK_NUMPAD1));
		reg.register(new SelectNoteDurationAction(ActionId.NOTE_DURATION_HALF, "Half", NoteDuration.HALF,
				KeyEvent.VK_2, KeyEvent.VK_NUMPAD2));
		reg.register(new SelectNoteDurationAction(ActionId.NOTE_DURATION_QUARTER, "Quarter", NoteDuration.QUARTER,
				KeyEvent.VK_3, KeyEvent.VK_NUMPAD3));
		reg.register(new SelectNoteDurationAction(ActionId.NOTE_DURATION_EIGHTH, "Eighth", NoteDuration.EIGHTH,
				KeyEvent.VK_4, KeyEvent.VK_NUMPAD4));
		reg.register(new SelectNoteDurationAction(ActionId.NOTE_DURATION_SIXTEENTH, "16th", NoteDuration.SIXTEENTH,
				KeyEvent.VK_5, KeyEvent.VK_NUMPAD5));
		reg.register(new SelectNoteDurationAction(ActionId.NOTE_DURATION_THIRTYSECOND, "32nd",
				NoteDuration.THIRTY_SECOND, KeyEvent.VK_6, KeyEvent.VK_NUMPAD6));

		// Note Accidentals
		reg.register(new SelectAccidentalAction(ActionId.NOTE_ACCIDENTAL_NATURAL, "Natural", Accidental.NATURAL,
				KeyEvent.VK_7, KeyEvent.VK_NUMPAD7));
		reg.register(new SelectAccidentalAction(ActionId.NOTE_ACCIDENTAL_FLAT, "Flat", Accidental.FLAT,
				KeyEvent.VK_8, KeyEvent.VK_NUMPAD8));
		reg.register(new SelectAccidentalAction(ActionId.NOTE_ACCIDENTAL_SHARP, "Sharp", Accidental.SHARP,
				KeyEvent.VK_9, KeyEvent.VK_NUMPAD9));

		// Note extra stubs
		reg.register(new StubAction(ActionId.NOTE_COLOR, "Color…").withMnemonic(KeyEvent.VK_C)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SLASH, 0)));
		reg.register(new StubAction(ActionId.NOTE_DURATION_SIXTYFOURTH, "Sixty-Fourth").withMnemonic(KeyEvent.VK_X));
		reg.register(new StubAction(ActionId.NOTE_DURATION_GRACE, "Grace").withMnemonic(KeyEvent.VK_G)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_EQUALS, 0)));
		reg.register(new StubAction(ActionId.NOTE_ACCIDENTAL_DOUBLE_FLAT, "Double Flat").withMnemonic(KeyEvent.VK_L));
		reg.register(new StubAction(ActionId.NOTE_ACCIDENTAL_DOUBLE_SHARP, "Double Sharp").withMnemonic(KeyEvent.VK_H));
		reg.register(new StubAction(ActionId.NOTE_ACCIDENTAL_COURTESY, "Courtesy Accidental").withMnemonic(KeyEvent.VK_C)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_LEFT_PARENTHESIS, 0)));
		reg.register(new StubAction(ActionId.NOTE_DYNAMICS_CRESCENDO, "Crescendo").withMnemonic(KeyEvent.VK_R)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_LESS, 0)));
		reg.register(new StubAction(ActionId.NOTE_DYNAMICS_DIMINUENDO, "Diminuendo").withMnemonic(KeyEvent.VK_I)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_GREATER, 0)));
		reg.register(new StubAction(ActionId.NOTE_ARTICULATION_ACCENT, "Accent").withMnemonic(KeyEvent.VK_E)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_EXCLAMATION_MARK, 0)));
		reg.register(new StubAction(ActionId.NOTE_ARTICULATION_DOT, "Dot").withMnemonic(KeyEvent.VK_O)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_PERIOD, 0)));
		reg.register(new StubAction(ActionId.NOTE_ARTICULATION_DOUBLE_DOT, "Double Dot").withMnemonic(KeyEvent.VK_O)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_COLON, 0)));
		reg.register(new StubAction(ActionId.NOTE_ARTICULATION_MARCATO, "Marcato").withMnemonic(KeyEvent.VK_M)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_CIRCUMFLEX, 0)));
		reg.register(new StubAction(ActionId.NOTE_ARTICULATION_SLUR, "Slur").withMnemonic(KeyEvent.VK_S)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_SEMICOLON, 0)));
		reg.register(new StubAction(ActionId.NOTE_ARTICULATION_STACCATISSIMO, "Staccatissimo").withMnemonic(KeyEvent.VK_S)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_QUOTE, 0)));
		reg.register(new StubAction(ActionId.NOTE_ARTICULATION_STACCATO, "Staccato").withMnemonic(KeyEvent.VK_S)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_COMMA, 0)));
		reg.register(new StubAction(ActionId.NOTE_ARTICULATION_TENUTO, "Tenuto").withMnemonic(KeyEvent.VK_T)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_UNDERSCORE, 0)));
		reg.register(new StubAction(ActionId.NOTE_ARTICULATION_TIE, "Tie").withMnemonic(KeyEvent.VK_T)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_SLASH, 0)));
		reg.register(new StubAction(ActionId.NOTE_STEM_UP, "Stem Up").withMnemonic(KeyEvent.VK_M)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_UP, InputEvent.SHIFT_DOWN_MASK)));
		reg.register(new StubAction(ActionId.NOTE_STEM_DOWN, "Stem Down").withMnemonic(KeyEvent.VK_M)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, InputEvent.SHIFT_DOWN_MASK)));

		// Zoom
		for (final ZoomAction.Type type : ZoomAction.Type.values()) {
			reg.register(new ZoomAction(type));
		}

		// Edit stubs
		reg.register(new StubAction(ActionId.EDIT_CUT, "Cut").withMnemonic(KeyEvent.VK_T)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_X, InputEvent.CTRL_DOWN_MASK)));
		reg.register(new StubAction(ActionId.EDIT_COPY, "Copy").withMnemonic(KeyEvent.VK_C)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.CTRL_DOWN_MASK)));
		reg.register(new StubAction(ActionId.EDIT_PASTE, "Paste").withMnemonic(KeyEvent.VK_P)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_V, InputEvent.CTRL_DOWN_MASK)));
		reg.register(new StubAction(ActionId.EDIT_BEAM, "Beam").withMnemonic(KeyEvent.VK_B)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_B, InputEvent.CTRL_DOWN_MASK)));
		reg.register(new StubAction(ActionId.EDIT_TRIPLET, "Triplet").withMnemonic(KeyEvent.VK_T)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_T, InputEvent.CTRL_DOWN_MASK)));
		reg.register(new StubAction(ActionId.EDIT_FIND, "Find…").withMnemonic(KeyEvent.VK_F)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK)));
		reg.register(new StubAction(ActionId.EDIT_FIND_NEXT, "Find Next").withMnemonic(KeyEvent.VK_N)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F3, 0)));
		reg.register(new StubAction(ActionId.EDIT_FIND_PREVIOUS, "Find Previous").withMnemonic(KeyEvent.VK_V)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F3, InputEvent.SHIFT_DOWN_MASK)));
		reg.register(new StubAction(ActionId.EDIT_GOTO_BAR, "Go to Bar…").withMnemonic(KeyEvent.VK_G)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_G, InputEvent.CTRL_DOWN_MASK)));
		reg.register(new StubAction(ActionId.EDIT_LYRICS_EDITOR, "Lyrics Editor…").withMnemonic(KeyEvent.VK_L)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_L, InputEvent.CTRL_DOWN_MASK)));
		reg.register(new StubAction(ActionId.EDIT_PROPERTIES, "Properties…").withMnemonic(KeyEvent.VK_P)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.ALT_DOWN_MASK)));

		// View stubs
		reg.register(new StubAction(ActionId.VIEW_LABEL_PANEL, "Staff Labels").withMnemonic(KeyEvent.VK_L));
		reg.register(new StubAction(ActionId.VIEW_BAR_NUMBER_PANEL, "Measure Numbers").withMnemonic(KeyEvent.VK_B));
		reg.register(new StubAction(ActionId.VIEW_STATUS_BAR, "Status Bar").withMnemonic(KeyEvent.VK_S));

		// Staff stubs
		reg.register(new StubAction(ActionId.STAFF_ADD, "Add Staff").withMnemonic(KeyEvent.VK_A)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.CTRL_DOWN_MASK)));
		reg.register(new StubAction(ActionId.STAFF_DELETE, "Delete Staff").withMnemonic(KeyEvent.VK_D)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_D, InputEvent.CTRL_DOWN_MASK)));
		reg.register(new StubAction(ActionId.STAFF_MOVE_UP, "Move Staff Up").withMnemonic(KeyEvent.VK_U)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_PAGE_UP,
						InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK)));
		reg.register(new StubAction(ActionId.STAFF_MOVE_DOWN, "Move Staff Down").withMnemonic(KeyEvent.VK_O)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_PAGE_DOWN,
						InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK)));
		reg.register(new StubAction(ActionId.STAFF_BRACKET_WITH_NEXT, "Bracket with Next").withMnemonic(KeyEvent.VK_B));
		reg.register(new StubAction(ActionId.STAFF_BRACE_WITH_NEXT, "Brace with Next").withMnemonic(KeyEvent.VK_R));
		reg.register(new StubAction(ActionId.STAFF_CONNECT_BARS, "Connect Bars").withMnemonic(KeyEvent.VK_C));
		reg.register(new StubAction(ActionId.STAFF_LAYER_WITH_NEXT, "Layer with Next").withMnemonic(KeyEvent.VK_L));
		reg.register(new StubAction(ActionId.STAFF_PROPERTIES, "Staff Properties…").withMnemonic(KeyEvent.VK_P)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0)));

		// Insert stubs
		reg.register(new StubAction(ActionId.INSERT_REST, "Rest").withMnemonic(KeyEvent.VK_R)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0)));
		reg.register(new StubAction(ActionId.INSERT_BAR_LINE, "Bar Line").withMnemonic(KeyEvent.VK_B)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, 0)));
		reg.register(new StubAction(ActionId.INSERT_MULTI_MEASURE_REST, "Multi-Measure Rest")
				.withMnemonic(KeyEvent.VK_M).withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_M, 0)));
		reg.register(new StubAction(ActionId.INSERT_SPACER, "Spacer").withMnemonic(KeyEvent.VK_S));
		reg.register(new StubAction(ActionId.INSERT_BOUNDARY_CHANGE, "Boundary Change…").withMnemonic(KeyEvent.VK_O)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_B, 0)));
		reg.register(new StubAction(ActionId.INSERT_MARKER, "Marker").withMnemonic(KeyEvent.VK_A));
		reg.register(new StubAction(ActionId.INSERT_BAR_LINE_DECORATED, "Bar Line (Decorated)…")
				.withMnemonic(KeyEvent.VK_L));
		reg.register(new StubAction(ActionId.INSERT_CLEF, "Clef…").withMnemonic(KeyEvent.VK_C)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_C, 0)));
		reg.register(new StubAction(ActionId.INSERT_DYNAMIC, "Dynamic…").withMnemonic(KeyEvent.VK_D)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_D, 0)));
		reg.register(new StubAction(ActionId.INSERT_DYNAMIC_VARIANCE, "Dynamic Variance…").withMnemonic(KeyEvent.VK_V)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Y, 0)));
		reg.register(new StubAction(ActionId.INSERT_FLOW_DIRECTION, "Flow Direction…").withMnemonic(KeyEvent.VK_F)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_W, 0)));
		reg.register(new StubAction(ActionId.INSERT_KEY_SIGNATURE, "Key Signature…").withMnemonic(KeyEvent.VK_K)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_K, 0)));
		reg.register(new StubAction(ActionId.INSERT_PERFORMANCE_STYLE, "Performance Style…")
				.withMnemonic(KeyEvent.VK_P).withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_P, 0)));
		reg.register(new StubAction(ActionId.INSERT_SPECIAL_ENDING, "Special Ending…").withMnemonic(KeyEvent.VK_E)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, 0)));
		reg.register(new StubAction(ActionId.INSERT_SUSTAIN_PEDAL, "Sustain Pedal…").withMnemonic(KeyEvent.VK_U)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_U, 0)));
		reg.register(new StubAction(ActionId.INSERT_TEMPO, "Tempo…").withMnemonic(KeyEvent.VK_T)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_T, 0)));
		reg.register(new StubAction(ActionId.INSERT_TEMPO_VARIANCE, "Tempo Variance…").withMnemonic(KeyEvent.VK_R)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_E, 0)));
		reg.register(new StubAction(ActionId.INSERT_TIME_SIGNATURE, "Time Signature…").withMnemonic(KeyEvent.VK_I)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_G, 0)));
		reg.register(new StubAction(ActionId.INSERT_INSTRUMENT_CHANGE, "Instrument Change…")
				.withMnemonic(KeyEvent.VK_H).withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_I, 0)));
		reg.register(new StubAction(ActionId.INSERT_MPC, "Multi-Point Controller…").withMnemonic(KeyEvent.VK_M)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_L, 0)));
		reg.register(new StubAction(ActionId.INSERT_OBJECT, "Object…").withMnemonic(KeyEvent.VK_J)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_O, 0)));

		// Tools & Help stubs
		reg.register(new StubAction(ActionId.TOOLS_MUTE_LIST, "Mute List").withMnemonic(KeyEvent.VK_M)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_M, 0)));
		reg.register(new StubAction(ActionId.TOOLS_TRANSPOSE_STAFF, "Transpose Staff").withMnemonic(KeyEvent.VK_T));
		reg.register(new StubAction(ActionId.HELP_HELP, "Help Topics…").withMnemonic(KeyEvent.VK_H)
				.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0)));
	}

}
