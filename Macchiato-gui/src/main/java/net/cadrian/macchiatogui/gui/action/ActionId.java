package net.cadrian.macchiatogui.gui.action;

public final class ActionId {

	private ActionId() {
	}

	// File
	public static final String FILE_NEW = "file.new";
	public static final String FILE_OPEN = "file.open";
	public static final String FILE_SAVE = "file.save";
	public static final String FILE_SAVE_AS = "file.saveAs";
	public static final String FILE_SAVE_ALL = "file.saveAll";
	public static final String FILE_INFO = "file.info";
	public static final String FILE_PAGE_SETUP = "file.pageSetup";
	public static final String FILE_PRINT_PREVIEW = "file.printPreview";
	public static final String FILE_PRINT = "file.print";
	public static final String FILE_EXPORT_PDF = "file.exportPdf";
	public static final String FILE_HISTORY = "file.history";
	public static final String FILE_QUIT = "file.quit";

	// Edit
	public static final String EDIT_UNDO = "edit.undo";
	public static final String EDIT_REDO = "edit.redo";
	public static final String EDIT_CUT = "edit.cut";
	public static final String EDIT_COPY = "edit.copy";
	public static final String EDIT_PASTE = "edit.paste";
	public static final String EDIT_REMOVE_CHORD_NOTE = "removeChordNote";
	public static final String EDIT_REMOVE_LEFT_ELEMENT = "removeLeftElement";
	public static final String EDIT_BEAM = "edit.beam";
	public static final String EDIT_TRIPLET = "edit.triplet";
	public static final String EDIT_FIND = "edit.find";
	public static final String EDIT_FIND_NEXT = "edit.findNext";
	public static final String EDIT_FIND_PREVIOUS = "edit.findPrevious";
	public static final String EDIT_GOTO_BAR = "edit.gotoBar";
	public static final String EDIT_LYRICS_EDITOR = "edit.lyricsEditor";
	public static final String EDIT_PROPERTIES = "edit.properties";

	// Navigation / Cursor
	public static final String CURSOR_LEFT = "cursorLeft";
	public static final String CURSOR_RIGHT = "cursorRight";
	public static final String CURSOR_UP = "cursorUp";
	public static final String CURSOR_DOWN = "cursorDown";
	public static final String CURSOR_UP_OCTAVE = "cursorUpOctave";
	public static final String CURSOR_DOWN_OCTAVE = "cursorDownOctave";
	public static final String CURSOR_LEFT_BAR = "cursorLeftBar";
	public static final String CURSOR_RIGHT_BAR = "cursorRightBar";
	public static final String CURSOR_HOME = "cursorHome";
	public static final String CURSOR_END = "cursorEnd";
	public static final String STAFF_PREVIOUS = "previousStaff";
	public static final String STAFF_NEXT = "nextStaff";

	// Selection
	public static final String SELECT_RIGHT = "selectRight";
	public static final String SELECT_LEFT = "selectLeft";
	public static final String SELECT_RIGHT_BAR = "selectRightBar";
	public static final String SELECT_LEFT_BAR = "selectLeftBar";
	public static final String SELECT_TO_END = "selectToEnd";
	public static final String SELECT_TO_HOME = "selectToHome";
	public static final String SELECTION_MOVE_UP = "selectionMoveUp";
	public static final String SELECTION_MOVE_DOWN = "selectionMoveDown";

	// Notation entry
	public static final String ENTER_NOTE = "enterNote";
	public static final String ENTER_CHORD = "enterChord";
	public static final String ENTER_SECONDARY_CHORD = "enterSecondaryChord";

	// Durations & Accidentals
	public static final String NOTE_COLOR = "notes.color";
	public static final String NOTE_DURATION_WHOLE = "noteDurationWhole";
	public static final String NOTE_DURATION_HALF = "noteDurationHalf";
	public static final String NOTE_DURATION_QUARTER = "noteDurationQuarter";
	public static final String NOTE_DURATION_EIGHTH = "noteDurationEight";
	public static final String NOTE_DURATION_SIXTEENTH = "noteDurationSixteenth";
	public static final String NOTE_DURATION_THIRTYSECOND = "noteDurationThirtysecond";
	public static final String NOTE_DURATION_SIXTYFOURTH = "notes.duration.sixtyfourth";
	public static final String NOTE_DURATION_GRACE = "notes.duration.grace";
	public static final String NOTE_DURATION_AUGMENT = "noteDurationAugment";
	public static final String NOTE_DURATION_DIMINISH = "noteDurationDiminish";
	public static final String NOTE_ACCIDENTAL_NATURAL = "noteAccidentalNatural";
	public static final String NOTE_ACCIDENTAL_FLAT = "noteAccidentalFlat";
	public static final String NOTE_ACCIDENTAL_SHARP = "noteAccidentalSharp";
	public static final String NOTE_ACCIDENTAL_DOUBLE_FLAT = "notes.accidental.doubleFlat";
	public static final String NOTE_ACCIDENTAL_DOUBLE_SHARP = "notes.accidental.doubleSharp";
	public static final String NOTE_ACCIDENTAL_COURTESY = "notes.accidental.courtesy";

	// Dynamics & Articulations & Stems
	public static final String NOTE_DYNAMICS_CRESCENDO = "notes.dynamics.crescendo";
	public static final String NOTE_DYNAMICS_DIMINUENDO = "notes.dynamics.diminuendo";
	public static final String NOTE_ARTICULATION_ACCENT = "notes.articulation.accent";
	public static final String NOTE_ARTICULATION_DOT = "notes.articulation.dot";
	public static final String NOTE_ARTICULATION_DOUBLE_DOT = "notes.articulation.doubleDot";
	public static final String NOTE_NOTEHEAD = "notes.notehead";
	public static final String NOTE_ARTICULATION_MARCATO = "notes.articulation.marcato";
	public static final String NOTE_ARTICULATION_SLUR = "notes.articulation.slur";
	public static final String NOTE_ARTICULATION_STACCATISSIMO = "notes.articulation.staccatissimo";
	public static final String NOTE_ARTICULATION_STACCATO = "notes.articulation.staccato";
	public static final String NOTE_ARTICULATION_TENUTO = "notes.articulation.tenuto";
	public static final String NOTE_ARTICULATION_TIE = "notes.articulation.tie";
	public static final String NOTE_STEM_UP = "notes.stem.up";
	public static final String NOTE_STEM_DOWN = "notes.stem.down";

	// View
	public static final String VIEW_LABEL_PANEL = "view.labelPanel";
	public static final String VIEW_BAR_NUMBER_PANEL = "view.barNumberPanel";
	public static final String VIEW_LAYERING_MODE = "view.layeringMode";
	public static final String VIEW_VIEWER_MODE = "toggleViewerMode";
	public static final String VIEW_SHOW_CROSSHAIR = "view.showCrosshair";
	public static final String VIEW_ZOOM_IN = "view.zoomIn";
	public static final String VIEW_ZOOM_OUT = "view.zoomOut";
	public static final String VIEW_ZOOM_DIALOG = "view.zoomDialog";
	public static final String VIEW_RESET_ZOOM = "view.resetZoom";
	public static final String VIEW_STATUS_BAR = "view.statusBar";

	// Staff
	public static final String STAFF_ADD = "staff.add";
	public static final String STAFF_DELETE = "staff.delete";
	public static final String STAFF_MOVE_UP = "staff.moveUp";
	public static final String STAFF_MOVE_DOWN = "staff.moveDown";
	public static final String STAFF_MUTE = "staff.mute";
	public static final String STAFF_BRACKET_WITH_NEXT = "staff.bracketWithNext";
	public static final String STAFF_BRACE_WITH_NEXT = "staff.braceWithNext";
	public static final String STAFF_CONNECT_BARS = "staff.connectBars";
	public static final String STAFF_LAYER_WITH_NEXT = "staff.layerWithNext";
	public static final String STAFF_PROPERTIES = "staff.properties";

	// Insert
	public static final String INSERT_NOTE = "insert.note";
	public static final String INSERT_REST = "insert.rest";
	public static final String INSERT_CHORD_MEMBER = "insert.chordMember";
	public static final String INSERT_BAR_LINE = "insert.barLine";
	public static final String INSERT_MULTI_MEASURE_REST = "insert.multiMeasureRest";
	public static final String INSERT_SPACER = "insert.spacer";
	public static final String INSERT_BOUNDARY_CHANGE = "insert.boundaryChange";
	public static final String INSERT_MARKER = "insert.marker";
	public static final String INSERT_BAR_LINE_DECORATED = "insert.barLineDecorated";
	public static final String INSERT_CLEF = "insert.clef";
	public static final String INSERT_DYNAMIC = "insert.dynamic";
	public static final String INSERT_DYNAMIC_VARIANCE = "insert.dynamicVariance";
	public static final String INSERT_FLOW_DIRECTION = "insert.flowDirection";
	public static final String INSERT_KEY_SIGNATURE = "insert.keySignature";
	public static final String INSERT_PERFORMANCE_STYLE = "insert.performanceStyle";
	public static final String INSERT_SPECIAL_ENDING = "insert.specialEnding";
	public static final String INSERT_SUSTAIN_PEDAL = "insert.sustainPedal";
	public static final String INSERT_TEMPO = "insert.tempo";
	public static final String INSERT_TEMPO_VARIANCE = "insert.tempoVariance";
	public static final String INSERT_TIME_SIGNATURE = "insert.timeSignature";
	public static final String INSERT_INSTRUMENT_CHANGE = "insert.instrumentChange";
	public static final String INSERT_MPC = "insert.mpc";
	public static final String INSERT_OBJECT = "insert.object";
	public static final String INSERT_TEXT = "insert.text";

	// Tools
	public static final String TOOLS_MUTE_LIST = "tools.muteList";
	public static final String TOOLS_TRANSPOSE_STAFF = "tools.transposeStaff";
	public static final String TOOLS_MANAGE_OBJECTS = "tools.manageObjects";
	public static final String TOOLS_USER_TOOL = "tools.userTool";
	public static final String TOOLS_OPTIONS = "tools.options";

	// Help
	public static final String HELP_HELP = "help.help";
	public static final String HELP_ABOUT = "help.about";

	// Playback
	public static final String PLAY_PAUSE_SCORE = "playPauseScore";
	public static final String STOP_SCORE = "stopScore";

}
