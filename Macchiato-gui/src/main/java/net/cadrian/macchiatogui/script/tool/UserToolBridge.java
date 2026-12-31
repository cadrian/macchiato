/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.script.tool;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.VarArgFunction;

import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.ClefOctaveShift;
import net.cadrian.macchiatogui.nwc.model.ClefType;
import net.cadrian.macchiatogui.nwc.model.KeySignature;
import net.cadrian.macchiatogui.nwc.model.Tonic;
import net.cadrian.macchiatogui.nwc.parser.NwctxtDocument;
import net.cadrian.macchiatogui.nwc.parser.NwctxtLine;
import net.cadrian.macchiatogui.nwc.parser.NwctxtSelection;
import net.cadrian.macchiatogui.nwc.parser.NwctxtValue;
import net.cadrian.macchiatogui.nwc.parser.NwctxtWriter;
import net.cadrian.macchiatogui.script.host.LuaHostBridge;

/**
 * Host implementation of the NWC {@code nwcut} user-tool object model. The
 * mutable nwctxt line DOM is the source of truth; Lua wrapper tables expose
 * parsed options and serialize back to those lines before save/write.
 */
final class UserToolBridge implements LuaHostBridge {

	static final int MODE_CLIP = 1;
	static final int MODE_FILE = 2;
	static final int rc_SUCCESS = 0;
	static final int rc_ERROR = 1;
	static final int rc_REPORT = 99;

	private static final Pattern NOTE_POS = Pattern
			.compile("(?<accidental>[nb#xv])?(?<position>-?\\d+(?:\\.\\d+)?)(?<extra>[)^]*)");
	private static final Pattern NUMBER = Pattern.compile("-?\\d+(?:\\.\\d+)?");

	private static final Set<String> TEXT_FIELDS = Set.of("Text", "Name", "Title", "Author", "Lyricist",
			"Copyright1", "Copyright2", "Comments", "Label", "LabelAbbr", "Group", "Typeface",
			"NotationTypeface");

	private final Map<String, LuaTable> classMetatables = new HashMap<>();
	private final IdentityHashMap<LuaValue, ToolLine> itemStates = new IdentityHashMap<>();
	private final IdentityHashMap<LuaValue, ToolStaff> staffStates = new IdentityHashMap<>();
	private final IdentityHashMap<LuaValue, ToolFile> fileStates = new IdentityHashMap<>();
	private final IdentityHashMap<LuaValue, NotePosState> notePosStates = new IdentityHashMap<>();
	private final IdentityHashMap<LuaValue, PlayContextState> playStates = new IdentityHashMap<>();

	private ToolFile document;
	private ToolFile currentFile;
	private NwctxtDocument inputDocument;
	private String inputText = "";
	private boolean clipMode;
	private boolean fileMode;
	private String fileName = "";
	private int mode = MODE_CLIP;
	private int itemLevel;
	private boolean itemLevelSet;
	private final StringBuilder output = new StringBuilder();
	private final List<String> warnings = new ArrayList<>();
	private boolean cancelled;
	private UserToolPromptHandler promptHandler = UserToolPromptHandler.DEFAULT;
	private long startNanos;
	private int exitStatus = rc_SUCCESS;
	private int inputLineIndex;
	private List<String> inputLines = List.of();

	UserToolBridge() {
	}

	void configure(final NwctxtDocument inputDocument, final String inputText, final boolean fileMode,
			final String fileName, final UserToolPromptHandler promptHandler) {
		this.inputDocument = inputDocument;
		this.inputText = inputText == null ? "" : inputText;
		this.fileMode = fileMode;
		this.clipMode = !fileMode;
		this.mode = fileMode ? MODE_FILE : MODE_CLIP;
		this.fileName = fileName == null ? "" : fileName;
		this.promptHandler = promptHandler == null ? UserToolPromptHandler.DEFAULT : promptHandler;
		this.itemLevel = 0;
		this.itemLevelSet = false;
		this.output.setLength(0);
		this.warnings.clear();
		this.cancelled = false;
		this.exitStatus = rc_SUCCESS;
		this.startNanos = System.nanoTime();
		this.inputLines = splitInputLines(this.inputText);
		this.inputLineIndex = 0;
		this.document = loadDocument(inputDocument, fileMode);
		this.currentFile = null;
		this.itemStates.clear();
		this.staffStates.clear();
		this.fileStates.clear();
		this.notePosStates.clear();
		this.playStates.clear();
	}

	private static List<String> splitInputLines(final String text) {
		final List<String> result = new ArrayList<>();
		for (final String line : (text == null ? "" : text).replace("\r", "").split("\n", -1)) {
			if (!line.isBlank()) {
				result.add(line);
			}
		}
		return result;
	}

	// -- result access ----------------------------------------------------

	String getOutput() {
		return output.toString();
	}

	List<String> getWarnings() {
		return Collections.unmodifiableList(warnings);
	}

	boolean isCancelled() {
		return cancelled;
	}

	int getExitStatus() {
		return exitStatus;
	}

	void setExitStatus(final int status) {
		exitStatus = status;
	}

	void setItemLevelFromSession() {
		// used by tests/harness if needed
	}

	// -- LuaHostBridge ----------------------------------------------------

	@Override
	public Varargs call(final String name, final Varargs args) {
		try {
			return dispatch(name, args);
		} catch (final LuaError e) {
			throw e;
		} catch (final RuntimeException e) {
			throw new LuaError(name + ": " + e.getMessage());
		}
	}

	private Varargs dispatch(final String name, final Varargs args) {
		if ("tool.registerClass".equals(name)) {
			classMetatables.put(args.arg1().tojstring(), args.arg(2).checktable());
			return LuaValue.NIL;
		}
		if (name.startsWith("nwcut.")) {
			return nwcutCall(name.substring("nwcut.".length()), args);
		}
		if (name.startsWith("tool.")) {
			final String rest = name.substring("tool.".length());
			final int dot = rest.indexOf('.');
			if (dot < 0) {
				return LuaValue.NIL;
			}
			final String className = rest.substring(0, dot);
			final String method = rest.substring(dot + 1);
			return switch (className) {
			case "nwcFile" -> fileCall(method, args);
			case "nwcStaff" -> staffCall(method, args);
			case "nwcItem" -> itemCall(method, args);
			case "nwcNotePos" -> notePosCall(method, args);
			case "nwcNotePosList" -> notePosListCall(method, args);
			case "nwcOptGroup" -> optGroupCall(method, args);
			case "nwcOptList" -> optListCall(method, args);
			case "nwcPlayContext" -> playContextCall(method, args);
			default -> LuaValue.NIL;
			};
		}
		return LuaValue.NIL;
	}

	// -- nwcut ------------------------------------------------------------

	private Varargs nwcutCall(final String method, final Varargs args) {
		switch (method) {
		case "loadFile":
			currentFile = document;
			syncFileFromWrapperIfNeeded();
			return wrapFile(currentFile);
		case "setlevel":
			itemLevel = args.arg1().optint(0);
			itemLevelSet = true;
			return LuaValue.NIL;
		case "items":
			return getitems();
		case "getitem":
			return getitem();
		case "writeline":
			for (int i = 1; i <= args.narg(); i++) {
				writeValue(args.arg(i));
			}
			output.append('\n');
			return LuaValue.NIL;
		case "write":
			for (int i = 1; i <= args.narg(); i++) {
				writeValue(args.arg(i));
			}
			return LuaValue.NIL;
		case "printline":
			output.append(args.arg1().tojstring()).append('\n');
			return LuaValue.NIL;
		case "warn":
			final StringBuilder warning = new StringBuilder();
			for (int i = 1; i <= args.narg(); i++) {
				if (i > 1) {
					warning.append(' ');
				}
				warning.append(args.arg(i).tojstring());
			}
			warnings.add(warning.toString());
			return LuaValue.NIL;
		case "encodeText":
			return LuaValue.valueOf(NwctxtWriter.encodeString(args.arg1().optjstring("")));
		case "decodeText":
			return LuaValue.valueOf(decodeText(args.arg1().optjstring("")));
		case "prompt":
			return prompt(args);
		case "msgbox": {
			final int rc = promptHandler.msgbox(args.arg1().optjstring(""), args.arg(2).optjstring(""));
			if (rc < 0) {
				cancelled = true;
				return LuaValue.NIL;
			}
			return LuaValue.valueOf(0);
		}
		case "askbox": {
			final int rc = promptHandler.askbox(args.arg1().optjstring(""), args.arg(2).optjstring(""),
					args.arg(3).optint(1));
			if (rc < 0) {
				cancelled = true;
				return LuaValue.NIL;
			}
			return LuaValue.valueOf(rc);
		}
		case "clock":
			return LuaValue.valueOf((System.nanoTime() - startNanos) / 1_000_000_000.0);
		case "nwcversion":
			return LuaValue.valueOf("2.75a");
		case "objtyp":
			return LuaValue.valueOf(extractObjType(args.arg1().optjstring("")));
		case "ClassifyLine":
			return LuaValue.valueOf(classifyLine(args.arg1().optjstring("")));
		case "ClassifyObjType":
			return LuaValue.valueOf(classifyObjType(args.arg1().optjstring("")));
		case "ClassifyOptTag":
			return LuaValue.valueOf(classifyOptTag(args.arg1().optjstring(""), args.arg(2).optjstring("")));
		case "GetAccidentalOffset":
			return LuaValue.valueOf(accidentalOffset(args.arg1().optjstring("")));
		case "GetClefStdCenterTone":
			return LuaValue.valueOf(clefCenterTone(args.arg1().optjstring("")));
		case "GetOffsetAccidental":
			return LuaValue.valueOf(offsetAccidental(args.arg1().optint(0)));
		case "typeOf":
			return typeOf(args.arg1());
		case "getprop":
			return getProp(args.arg1().optjstring(""));
		case "CaptureOptData":
			return captureOptData(args.arg1().optint(0), args.arg(2).optjstring(""), args.arg(3).optjstring(""),
					args.arg(4).optjstring(""));
		default:
			return LuaValue.NIL;
		}
	}

	private void writeValue(final LuaValue value) {
		if (value.isnil()) {
			return;
		}
		if (value.istable()) {
			final LuaValue writeUsing = value.get("WriteUsing");
			if (writeUsing.isfunction()) {
				final StringBuilder sb = new StringBuilder();
				final LuaValue writer = new VarArgFunction() {
					@Override
					public Varargs invoke(final Varargs a) {
						for (int i = 1; i <= a.narg(); i++) {
							sb.append(a.arg(i).tojstring());
						}
						return NIL;
					}
				};
				writeUsing.call(value, writer);
				output.append(sb);
				return;
			}
		}
		output.append(value.tojstring());
	}

	private Varargs prompt(final Varargs args) {
		final String message = args.arg1().optjstring("");
		String datatype = args.narg() >= 2 && args.arg(2).isstring() ? args.arg(2).tojstring() : "*";
		LuaValue listvals = LuaValue.NIL;
		LuaValue defaultValue = LuaValue.NIL;
		if ("&".equals(datatype)) {
			listvals = args.arg(3);
			defaultValue = args.arg(4);
		} else if (datatype.startsWith("|")) {
			defaultValue = args.arg(3);
		} else {
			defaultValue = args.arg(3);
		}
		final LuaValue result = promptHandler.prompt(message, datatype, listvals, defaultValue);
		if (result == null || result.isnil()) {
			cancelled = true;
			return LuaValue.NIL;
		}
		return result;
	}

	private static String decodeText(final String data) {
		if (data == null) {
			return "";
		}
		if (data.length() >= 2 && data.charAt(0) == '"' && data.charAt(data.length() - 1) == '"') {
			final String inner = data.substring(1, data.length() - 1);
			final StringBuilder sb = new StringBuilder(inner.length());
			boolean escaped = false;
			for (int i = 0; i < inner.length(); i++) {
				final char c = inner.charAt(i);
				if (escaped) {
					switch (c) {
					case 'n' -> sb.append('\n');
					case 't' -> sb.append('\t');
					case 'r' -> sb.append('\r');
					default -> sb.append(c);
					}
					escaped = false;
				} else if (c == '\\') {
					escaped = true;
				} else {
					sb.append(c);
				}
			}
			if (escaped) {
				sb.append('\\');
			}
			return sb.toString();
		}
		return data;
	}

	private Varargs getitems() {
		final int[] index = { inputLineIndex };
		final LuaValue iterator = new VarArgFunction() {
			@Override
			public Varargs invoke(final Varargs args) {
				if (index[0] >= inputLines.size()) {
					return LuaValue.NIL;
				}
				final String line = inputLines.get(index[0]++);
				return nextItemValue(line);
			}
		};
		return iterator;
	}

	private Varargs getitem() {
		if (inputLineIndex >= inputLines.size()) {
			return LuaValue.NIL;
		}
		final String line = inputLines.get(inputLineIndex++);
		return nextItemValue(line);
	}

	private Varargs nextItemValue(final String line) {
		if (itemLevel <= 0) {
			return LuaValue.valueOf(line);
		}
		if (line == null || line.isBlank() || !line.startsWith("|")) {
			return LuaValue.valueOf(line == null ? "" : line);
		}
		try {
			return wrapItem(createLine(line, itemLevel >= 2));
		} catch (final RuntimeException e) {
			return LuaValue.valueOf(line);
		}
	}

	private Varargs getProp(final String prop) {
		return switch (prop) {
		case "FileName" -> LuaValue.valueOf(fileName);
		case "SavePending" -> LuaValue.FALSE;
		case "StartingLine" -> LuaValue.valueOf("!" + inputDocument.getHeader());
		case "EndingLine" -> LuaValue.valueOf("!" + inputDocument.getFooter());
		case "HdrVersion" -> LuaValue.valueOf(headerVersion(inputDocument.getHeader()));
		case "Mode" -> LuaValue.valueOf(mode);
		case "ReturnMode" -> LuaValue.valueOf(fileMode ? MODE_FILE : MODE_CLIP);
		case "ItemLevel" -> LuaValue.valueOf(itemLevel);
		default -> LuaValue.NIL;
		};
	}

	private static String headerVersion(final String header) {
		if (header == null) {
			return "";
		}
		final Matcher m = Pattern.compile("\\(([^)]+)\\)").matcher(header);
		return m.find() ? m.group(1) : header;
	}

	private static String extractObjType(final String line) {
		if (line == null) {
			return "";
		}
		final String trimmed = line.startsWith("|") ? line.substring(1) : line;
		final int end = trimmed.indexOf('|');
		return end < 0 ? trimmed : trimmed.substring(0, end);
	}

	private static int classifyLine(final String line) {
		if (line == null) {
			return 4;
		}
		final String trimmed = line.stripLeading();
		if (trimmed.startsWith("!")) {
			return 1;
		}
		if (trimmed.startsWith("--") || trimmed.startsWith("//")) {
			return 2;
		}
		if (trimmed.startsWith("|")) {
			return 3;
		}
		return 4;
	}

	private static int classifyObjType(final String objType) {
		if (objType == null || objType.isBlank()) {
			return 5;
		}
		switch (objType) {
		case "Editor", "SongInfo", "PgSetup", "PgMargins", "Font":
			return 1;
		case "AddStaff", "StaffProperties", "StaffInstrument", "Lyrics":
			return 2;
		case "Lyric1", "Lyric2", "Lyric3", "Lyric4", "Lyric5", "Lyric6", "Lyric7", "Lyric8":
			return 3;
		default:
			return 4;
		}
	}

	private static String classifyOptTag(final String objType, final String tag) {
		if (tag == null) {
			return "raw";
		}
		if ("Pos".equals(tag) || "Pos2".equals(tag)) {
			return "notepos";
		}
		if ("Opts".equals(tag)) {
			return "assoc";
		}
		if ("Dur".equals(tag) || "Dur2".equals(tag) || "Endings".equals(tag) || "DynVel".equals(tag)
				|| "Bank".equals(tag) || "Signature".equals(tag) || "WithNextStaff".equals(tag)
				|| "Target".equals(tag) || tag.startsWith("Pt")) {
			return "list";
		}
		if (TEXT_FIELDS.contains(tag)) {
			return "text";
		}
		if (tag.contains("Name") || tag.contains("Text") || tag.contains("Label") || tag.contains("Title")) {
			return "utext";
		}
		return "number";
	}

	private static int accidentalOffset(final String acc) {
		if (acc == null || acc.isEmpty()) {
			return 0;
		}
		return switch (acc.charAt(0)) {
		case 'v' -> -2;
		case 'b' -> -1;
		case 'n' -> 0;
		case '#' -> 1;
		case 'x' -> 2;
		default -> 0;
		};
	}

	private static String offsetAccidental(final int offset) {
		return switch (offset) {
		case -2 -> "v";
		case -1 -> "b";
		case 0 -> "n";
		case 1 -> "#";
		case 2 -> "x";
		default -> "";
		};
	}

	private static int clefCenterTone(final String clef) {
		if (clef == null) {
			return 71;
		}
		return switch (clef.toLowerCase(Locale.ENGLISH)) {
		case "bass" -> 50;
		case "alto" -> 60;
		case "tenor" -> 57;
		case "percussion" -> 60;
		default -> 71;
		};
	}

	private static Varargs typeOf(final LuaValue value) {
		if (value == null || value.isnil()) {
			return LuaValue.valueOf("nil");
		}
		if (value.istable()) {
			final LuaValue id = value.get("ID");
			if (id.isstring()) {
				return id;
			}
			return LuaValue.valueOf("table");
		}
		return LuaValue.valueOf(value.typename());
	}

	private Varargs captureOptData(final int level, final String objType, final String tag, final String data) {
		final String kind = classifyOptTag(objType, tag);
		return switch (kind) {
		case "notepos" -> wrapNotePosListFromText(data);
		case "assoc" -> wrapOptGroup(data);
		case "list" -> wrapOptList(data);
		default -> LuaValue.valueOf(data);
		};
	}

	// -- nwcFile ----------------------------------------------------------

	private Varargs fileCall(final String method, final Varargs args) {
		switch (method) {
		case "new":
			return wrapFile(createEmptyFile(fileMode));
		case "load": {
			final LuaTable self = args.arg1().checktable();
			final ToolFile file = fileFor(self);
			final List<String> lines = collectIterator(args.arg(2));
			final NwctxtDocument doc = parseLines(lines);
			final ToolFile loaded = loadDocument(doc, fileMode);
			populateFileWrapper(self, loaded);
			return self;
		}
		case "forSelection": {
			final ToolFile file = fileFor(args.arg1());
			final LuaValue fn = args.arg(2);
			if (file == null || !fn.isfunction()) {
				return args.arg1();
			}
			forSelection(file, fn);
			return args.arg1();
		}
		case "getSelection": {
			final ToolFile file = fileFor(args.arg1());
			if (file == null || file.staffs.isEmpty()) {
				return LuaValue.NIL;
			}
			final int active = clamp(file.activeStaff, 0, file.staffs.size() - 1);
			final ToolStaff staff = file.staffs.get(active);
			final int count = itemCount(staff);
			int start = file.selectionStart;
			int end = file.selectionEnd;
			if (start < 1 || end < start || end > count) {
				start = 1;
				end = count;
			}
			return LuaValue.varargsOf(new LuaValue[] { wrapStaff(staff), LuaValue.valueOf(start),
					LuaValue.valueOf(end) });
		}
		case "setSelection": {
			final ToolFile file = fileFor(args.arg1());
			if (file == null) {
				return args.arg1();
			}
			setFileSelection(file, args);
			return args.arg1();
		}
		case "save":
			saveFile(args.arg1(), args.narg() >= 2 ? args.arg(2) : LuaValue.NIL);
			return LuaValue.NIL;
		case "__tostring":
			final ToolFile file = fileFor(args.arg1());
			return LuaValue.valueOf(file == null ? "" : serializeFile(file));
		default:
			return LuaValue.NIL;
		}
	}

	private ToolFile createEmptyFile(final boolean fileMode) {
		final ToolFile file = new ToolFile();
		file.header = "NoteWorthyComposer(2.751)";
		file.footer = "NoteWorthyComposer-End";
		file.clipMode = !fileMode;
		ensureFileMetadata(file);
		return file;
	}

	private void ensureFileMetadata(final ToolFile file) {
		if (file.editor == null) {
			file.editor = createSyntheticLine("Editor", null, emptyOpts());
			file.editor.line = new NwctxtLine("Editor");
		}
		if (file.songInfo == null) {
			file.songInfo = createSyntheticLine("SongInfo", null, emptyOpts());
			file.songInfo.line = new NwctxtLine("SongInfo");
		}
		if (file.pgSetup == null) {
			file.pgSetup = createSyntheticLine("PgSetup", null, emptyOpts());
			file.pgSetup.line = new NwctxtLine("PgSetup");
		}
		if (file.pgMargins == null) {
			file.pgMargins = createSyntheticLine("PgMargins", null, emptyOpts());
			file.pgMargins.line = new NwctxtLine("PgMargins");
		}
	}

	private LuaTable wrapFile(final ToolFile file) {
		for (final Map.Entry<LuaValue, ToolFile> e : fileStates.entrySet()) {
			if (e.getValue() == file && e.getKey().istable()) {
				return (LuaTable) e.getKey();
			}
		}
		final LuaTable table = new LuaTable();
		final LuaTable meta = classMetatables.get("nwcFile");
		if (meta != null) {
			table.setmetatable(meta);
		}
		table.set("ID", "nwcFile");
		populateFileWrapper(table, file);
		return table;
	}

	private void populateFileWrapper(final LuaTable table, final ToolFile file) {
		fileStates.put(table, file);
		table.set("Editor", file.editor == null ? LuaValue.NIL : wrapItem(file.editor));
		table.set("SongInfo", file.songInfo == null ? LuaValue.NIL : wrapItem(file.songInfo));
		table.set("PgSetup", file.pgSetup == null ? LuaValue.NIL : wrapItem(file.pgSetup));
		table.set("PgMargins", file.pgMargins == null ? LuaValue.NIL : wrapItem(file.pgMargins));
		final LuaTable fonts = new LuaTable();
		for (final ToolLine font : file.fonts) {
			final String style = font.opts.get("Style").optjstring("");
			fonts.set(style.isEmpty() ? "Font" + file.fonts.indexOf(font) : style, wrapItem(font));
		}
		table.set("Font", fonts);
		final LuaTable staffs = new LuaTable();
		int index = 1;
		for (final ToolStaff staff : file.staffs) {
			staffs.set(index++, wrapStaff(staff));
		}
		table.set("Staff", staffs);
	}

	private ToolFile fileFor(final LuaValue value) {
		if (value == null || !value.istable()) {
			return null;
		}
		final ToolFile file = fileStates.get(value);
		if (file != null) {
			return file;
		}
		if (currentFile != null) {
			return currentFile;
		}
		return document;
	}

	private void syncFileFromWrapperIfNeeded() {
		// loaded lazily; individual items sync on serialize
	}

	private List<String> collectIterator(final LuaValue iterator) {
		final List<String> result = new ArrayList<>();
		if (iterator == null || !iterator.isfunction()) {
			return result;
		}
		while (true) {
			final Varargs value = iterator.call();
			if (value.narg() == 0 || value.arg1().isnil()) {
				break;
			}
			final LuaValue item = value.arg1();
			if (item.isstring()) {
				result.add(item.tojstring());
			} else if (item.istable()) {
				final ToolLine line = itemFor(item);
				if (line != null) {
					syncLine(line);
					result.add(line.line == null ? "" : NwctxtWriter.write(line.line));
				} else {
					result.add(item.tojstring());
				}
			} else {
				result.add(item.tojstring());
			}
			if (result.size() > 100000) {
				break;
			}
		}
		return result;
	}

	private NwctxtDocument parseLines(final List<String> lines) {
		final List<String> normalized = new ArrayList<>();
		for (final String line : lines) {
			if (line != null && !line.isBlank()) {
				normalized.add(line);
			}
		}
		if (normalized.isEmpty() || !normalized.get(0).startsWith("!")) {
			normalized.add(0, "!NoteWorthyComposer(2.751)");
		}
		if (!normalized.get(normalized.size() - 1).startsWith("!")) {
			normalized.add("!NoteWorthyComposer-End");
		}
		return NwctxtDocument.parse(String.join("\n", normalized) + "\n");
	}

	private void setFileSelection(final ToolFile file, final Varargs args) {
		if (args.narg() < 2) {
			return;
		}
		int argIndex = 2;
		final LuaValue first = args.arg(argIndex);
		final ToolStaff firstStaff = staffFor(first);
		if (firstStaff != null) {
			file.activeStaff = file.staffs.indexOf(firstStaff);
			file.selectionStart = 1;
			file.selectionEnd = itemCount(firstStaff);
			argIndex++;
		} else if (first.isnumber()) {
			// Either a staff index (with start/end following) or a start index.
			if (args.narg() >= 4) {
				file.activeStaff = clamp(first.toint() - 1, 0, Math.max(0, file.staffs.size() - 1));
				file.selectionStart = args.arg(3).toint();
				file.selectionEnd = args.arg(4).toint();
				return;
			}
			if (file.staffs.size() > 0) {
				file.selectionStart = args.arg(2).toint();
				file.selectionEnd = args.arg(3).toint();
				return;
			}
		}
		if (args.narg() >= argIndex) {
			file.selectionStart = args.arg(argIndex).optint(file.selectionStart);
			if (args.narg() >= argIndex + 1) {
				file.selectionEnd = args.arg(argIndex + 1).optint(file.selectionEnd);
			}
		}
	}

	private void saveFile(final LuaValue self, final LuaValue writer) {
		final ToolFile file = fileFor(self);
		if (file == null) {
			return;
		}
		syncFile(file);
		final String text = serializeFile(file);
		if (writer.isfunction()) {
			final String[] lines = text.split("\n", -1);
			final int count = lines.length > 0 && lines[lines.length - 1].isEmpty() ? lines.length - 1 : lines.length;
			for (int i = 0; i < count; i++) {
				writer.call(LuaValue.valueOf(lines[i]));
			}
		} else {
			output.append(text);
			if (!text.endsWith("\n")) {
				output.append('\n');
			}
		}
	}

	private void syncFile(final ToolFile file) {
		for (final ToolLine line : file.fileLines) {
			syncLine(line);
		}
		ensureFileMetadata(file);
		for (final ToolLine meta : new ToolLine[] { file.editor, file.songInfo, file.pgSetup, file.pgMargins }) {
			if (meta != null) {
				syncLine(meta);
				if (meta.line != null && !meta.line.getFields().isEmpty() && !file.fileLines.contains(meta)) {
					file.fileLines.add(meta);
				}
			}
		}
		for (final ToolStaff staff : file.staffs) {
			syncStaff(staff);
		}
	}

	private String serializeFile(final ToolFile file) {
		final StringBuilder result = new StringBuilder();
		result.append('!').append(file.header).append('\n');
		for (final ToolLine line : file.fileLines) {
			if (line.line != null) {
				result.append(NwctxtWriter.write(line.line)).append('\n');
			}
		}
		for (final ToolStaff staff : file.staffs) {
			result.append(serializeStaff(staff));
		}
		result.append('!').append(file.footer).append('\n');
		return result.toString();
	}

	private void forSelection(final ToolFile file, final LuaValue fn) {
		if (file.staffs.isEmpty()) {
			return;
		}
		final int active = clamp(file.activeStaff, 0, file.staffs.size() - 1);
		final ToolStaff staff = file.staffs.get(active);
		final LuaTable items = itemsTable(staff);
		final int count = items.length();
		int start = file.selectionStart;
		int end = file.selectionEnd;
		if (start < 1 || end < start || end > count) {
			start = 1;
			end = count;
		}
		final List<LuaTable> selected = new ArrayList<>();
		for (int i = start; i <= end; i++) {
			final LuaValue v = items.get(i);
			if (v.istable() && itemFor(v) != null) {
				selected.add((LuaTable) v);
			}
		}
		final List<LuaTable> before = new ArrayList<>();
		for (int i = 1; i < start; i++) {
			final LuaValue v = items.get(i);
			if (v.istable()) {
				before.add((LuaTable) v);
			}
		}
		final List<LuaTable> after = new ArrayList<>();
		for (int i = end + 1; i <= count; i++) {
			final LuaValue v = items.get(i);
			if (v.istable()) {
				after.add((LuaTable) v);
			}
		}

		final List<LuaTable> result = new ArrayList<>(before);
		int selectedResultCount = 0;
		int selIndex = 1;
		if (file.clipMode) {
			for (final LuaTable fake : createFakeContext(staff)) {
				fn.call(fake, LuaValue.valueOf(selIndex++), LuaValue.FALSE);
			}
		}
		for (int i = 0; i < selected.size(); i++) {
			final LuaTable item = selected.get(i);
			final boolean last = i == selected.size() - 1;
			final Varargs r = fn.call(item, LuaValue.valueOf(selIndex), LuaValue.valueOf(last));
			final LuaValue ret = r.narg() == 0 ? LuaValue.NIL : r.arg1();
			selIndex++;
			if (ret.isnil() || ret.isboolean() && !ret.toboolean()) {
				result.add(item);
				selectedResultCount++;
			} else if (ret.isstring() && "delete".equals(ret.tojstring())) {
				// remove
			} else if (ret.istable()) {
				final ToolLine retLine = itemFor(ret);
				if (retLine != null) {
					result.add((LuaTable) ret);
					selectedResultCount++;
				} else {
					final LuaTable list = ret.checktable();
					for (int k = 1; k <= list.length(); k++) {
						final LuaValue entry = list.get(k);
						if (entry.istable() && (itemFor(entry) != null || entry.getmetatable() != null)) {
							result.add((LuaTable) entry);
							selectedResultCount++;
						} else if (entry.isstring()) {
							final ToolLine parsed = createLine(entry.tojstring(), true);
							result.add(wrapItem(parsed));
							selectedResultCount++;
						}
					}
				}
			}
		}
		result.addAll(after);
		setItems(items, result);
		file.selectionStart = selectedResultCount > 0 ? start : 1;
		file.selectionEnd = selectedResultCount > 0 ? start + selectedResultCount - 1 : result.size();
	}

	private List<LuaTable> createFakeContext(final ToolStaff staff) {
		final List<LuaTable> result = new ArrayList<>();
		if (staff.staffInstrument != null) {
			syncLine(staff.staffInstrument);
			final LuaTable opts = new LuaTable();
			final LuaValue trans = staff.staffInstrument.opts.get("Trans");
			if (!trans.isnil()) {
				opts.set("Trans", trans);
			}
			final ToolLine fake = createSyntheticLine("Instrument", null, opts);
			fake.fake = true;
			result.add(wrapItem(fake));
		}
		// Preceding User items are represented as fake context when present in a
		// clip document. (Whole-file mode always has the real items in Items.)
		return result;
	}

	private void setItems(final LuaTable items, final List<LuaTable> newItems) {
		final int oldCount = items.length();
		for (int i = 0; i < newItems.size(); i++) {
			items.set(i + 1, newItems.get(i));
		}
		for (int i = newItems.size() + 1; i <= oldCount; i++) {
			items.set(i, LuaValue.NIL);
		}
	}

	private LuaTable itemsTable(final ToolStaff staff) {
		final LuaValue value = staff.wrapper == null ? LuaValue.NIL : staff.wrapper.get("Items");
		final LuaTable table = value.istable() ? value.checktable() : null;
		if (table != null) {
			return table;
		}
		final LuaTable created = new LuaTable();
		staff.wrapper.set("Items", created);
		return created;
	}

	private int itemCount(final ToolStaff staff) {
		if (staff.wrapper == null) {
			return 0;
		}
		final LuaValue items = staff.wrapper.get("Items");
		return items.istable() ? items.length() : 0;
	}

	// -- nwcStaff ---------------------------------------------------------

	private Varargs staffCall(final String method, final Varargs args) {
		switch (method) {
		case "new":
			return wrapStaff(createEmptyStaff());
		case "add": {
			final ToolStaff staff = staffFor(args.arg1());
			if (staff == null) {
				return LuaValue.NIL;
			}
			final LuaValue itemValue = args.arg(2);
			if (itemValue.istable()) {
				final LuaTable items = itemsTable(staff);
				items.set(items.length() + 1, itemValue);
			}
			return LuaValue.NIL;
		}
		case "save": {
			final ToolStaff staff = staffFor(args.arg1());
			if (staff == null) {
				return LuaValue.NIL;
			}
			syncStaff(staff);
			final String text = serializeStaff(staff);
			final LuaValue writer = args.narg() >= 2 ? args.arg(2) : LuaValue.NIL;
			if (writer.isfunction()) {
				final String[] lines = text.split("\n", -1);
				final int count = lines.length > 0 && lines[lines.length - 1].isEmpty() ? lines.length - 1
						: lines.length;
				for (int i = 0; i < count; i++) {
					writer.call(LuaValue.valueOf(lines[i]));
				}
			} else {
				output.append(text);
			}
			return LuaValue.NIL;
		}
		case "__tostring": {
			final ToolStaff staff = staffFor(args.arg1());
			if (staff == null) {
				return LuaValue.valueOf("");
			}
			syncStaff(staff);
			return LuaValue.valueOf(serializeStaff(staff));
		}
		default:
			return LuaValue.NIL;
		}
	}

	private ToolStaff createEmptyStaff() {
		final ToolStaff staff = new ToolStaff();
		staff.addStaff = createSyntheticLine("AddStaff", null, emptyOpts());
		staff.staffProperties = createSyntheticLine("StaffProperties", null, emptyOpts());
		staff.staffInstrument = createSyntheticLine("StaffInstrument", null, emptyOpts());
		staff.lyrics = createSyntheticLine("Lyrics", null, emptyOpts());
		staff.metadata.add(staff.addStaff);
		staff.metadata.add(staff.staffProperties);
		staff.metadata.add(staff.staffInstrument);
		staff.metadata.add(staff.lyrics);
		return staff;
	}

	private LuaTable wrapStaff(final ToolStaff staff) {
		if (staff.wrapper != null) {
			return staff.wrapper;
		}
		final LuaTable table = new LuaTable();
		final LuaTable meta = classMetatables.get("nwcStaff");
		if (meta != null) {
			table.setmetatable(meta);
		}
		table.set("ID", "nwcStaff");
		staff.wrapper = table;
		staffStates.put(table, staff);
		table.set("AddStaff", staff.addStaff == null ? LuaValue.NIL : wrapItem(staff.addStaff));
		table.set("StaffProperties",
				staff.staffProperties == null ? LuaValue.NIL : wrapItem(staff.staffProperties));
		table.set("StaffInstrument",
				staff.staffInstrument == null ? LuaValue.NIL : wrapItem(staff.staffInstrument));
		table.set("Lyrics", staff.lyrics == null ? LuaValue.NIL : wrapItem(staff.lyrics));
		final LuaTable lyricList = new LuaTable();
		for (int i = 0; i < staff.lyricLines.size(); i++) {
			lyricList.set(i + 1, wrapItem(staff.lyricLines.get(i)));
		}
		table.set("Lyric", lyricList);
		final LuaTable items = new LuaTable();
		for (int i = 0; i < staff.itemLines.size(); i++) {
			items.set(i + 1, wrapItem(staff.itemLines.get(i)));
		}
		table.set("Items", items);
		return table;
	}

	private ToolStaff staffFor(final LuaValue value) {
		if (value == null || !value.istable()) {
			return null;
		}
		return staffStates.get(value);
	}

	private void syncStaff(final ToolStaff staff) {
		staff.metadata.clear();
		addStaffMeta(staff, staff.addStaff);
		addStaffMeta(staff, staff.staffProperties);
		addStaffMeta(staff, staff.staffInstrument);
		addStaffMeta(staff, staff.lyrics);
		for (final ToolLine lyric : staff.lyricLines) {
			addStaffMeta(staff, lyric);
		}
		for (final ToolLine line : staff.metadata) {
			syncLine(line);
		}
		if (staff.wrapper != null) {
			final LuaValue itemsValue = staff.wrapper.get("Items");
			if (itemsValue.istable()) {
				final LuaTable items = itemsValue.checktable();
				final List<ToolLine> newItems = new ArrayList<>();
				for (int i = 1; i <= items.length(); i++) {
					final LuaValue v = items.get(i);
					if (v.istable()) {
						ToolLine line = itemFor(v);
						if (line == null) {
							line = createLine(v.tojstring(), true);
						}
						syncLine(line);
						newItems.add(line);
					}
				}
				staff.itemLines = newItems;
			}
			if (staff.wrapper.get("StaffProperties").istable()) {
				final ToolLine sp = itemFor(staff.wrapper.get("StaffProperties").checktable());
				if (sp != null) {
					staff.staffProperties = sp;
				}
			}
			if (staff.wrapper.get("AddStaff").istable()) {
				final ToolLine a = itemFor(staff.wrapper.get("AddStaff").checktable());
				if (a != null) {
					staff.addStaff = a;
				}
			}
			if (staff.wrapper.get("StaffInstrument").istable()) {
				final ToolLine a = itemFor(staff.wrapper.get("StaffInstrument").checktable());
				if (a != null) {
					staff.staffInstrument = a;
				}
			}
			if (staff.wrapper.get("Lyric").istable()) {
				final LuaTable lyricTable = staff.wrapper.get("Lyric").checktable();
				for (int i = 1; i <= lyricTable.length(); i++) {
					final LuaValue v = lyricTable.get(i);
					if (v.istable()) {
						final ToolLine line = itemFor(v);
						if (line != null && !staff.lyricLines.contains(line)) {
							staff.lyricLines.add(line);
						}
					}
				}
			}
		}
		for (final ToolLine line : staff.itemLines) {
			syncLine(line);
		}
	}

	private static void addStaffMeta(final ToolStaff staff, final ToolLine line) {
		if (line != null && line.line != null) {
			staff.metadata.add(line);
		}
	}

	private String serializeStaff(final ToolStaff staff) {
		final StringBuilder result = new StringBuilder();
		for (final ToolLine line : staff.metadata) {
			if (line.line != null) {
				result.append(NwctxtWriter.write(line.line)).append('\n');
			}
		}
		for (final ToolLine line : staff.itemLines) {
			if (line.line != null && !line.fake) {
				result.append(NwctxtWriter.write(line.line)).append('\n');
			}
		}
		return result.toString();
	}

	// -- nwcItem ----------------------------------------------------------

	private Varargs itemCall(final String method, final Varargs args) {
		switch (method) {
		case "new": {
			final String text = args.arg1().optjstring("");
			final int level = args.narg() >= 2 ? args.arg(2).optint(itemLevel) : itemLevel;
			final ToolLine line = createLine(text, level >= 2);
			return wrapItem(line);
		}
		case "__tostring": {
			final ToolLine line = itemFor(args.arg1());
			if (line == null) {
				return LuaValue.valueOf("");
			}
			syncLine(line);
			return LuaValue.valueOf(line.line == null ? "" : NwctxtWriter.write(line.line));
		}
		case "WriteUsing": {
			final ToolLine line = itemFor(args.arg1());
			if (line == null) {
				return LuaValue.NIL;
			}
			syncLine(line);
			if (line.line != null && args.narg() >= 2 && args.arg(2).isfunction()) {
				args.arg(2).call(LuaValue.valueOf(NwctxtWriter.write(line.line)));
			}
			return LuaValue.NIL;
		}
		case "IsFake": {
			final ToolLine line = itemFor(args.arg1());
			return LuaValue.valueOf(line != null && line.fake);
		}
		case "Is": {
			final ToolLine line = itemFor(args.arg1());
			return LuaValue.valueOf(line != null && line.objType.equals(args.arg(2).optjstring("")));
		}
		case "GetUserType": {
			final ToolLine line = itemFor(args.arg1());
			return line == null || line.userType == null || line.userType.isEmpty()
					? LuaValue.FALSE
					: LuaValue.valueOf(line.userType);
		}
		case "IsNoteRestChord": {
			final ToolLine line = itemFor(args.arg1());
			return LuaValue.valueOf(line != null && isNoteRestChord(line.objType));
		}
		case "ContainsNotes": {
			final ToolLine line = itemFor(args.arg1());
			return LuaValue.valueOf(line != null && isNoteRestChord(line.objType)
					&& !"Rest".equals(line.objType) && !allNotePositions(line).isEmpty());
		}
		case "HasDuration": {
			final ToolLine line = itemFor(args.arg1());
			if (line == null || !isNoteRestChord(line.objType)) {
				return LuaValue.FALSE;
			}
			final LuaValue dur = line.opts.get("Dur");
			if (dur.isnil()) {
				return LuaValue.FALSE;
			}
			if (dur.istable() && !dur.get("Grace").isnil()) {
				return LuaValue.FALSE;
			}
			return LuaValue.TRUE;
		}
		case "Get":
			return itemGet(args.arg1(), args, false);
		case "GetNum":
			return itemGet(args.arg1(), args, true);
		case "Set": {
			final ToolLine line = itemFor(args.arg1());
			if (line == null || args.narg() < 3) {
				return LuaValue.NIL;
			}
			final String key = args.arg(2).optjstring("");
			line.opts.set(key, args.arg(3));
			return args.arg(3);
		}
		case "Provide": {
			final ToolLine line = itemFor(args.arg1());
			if (line == null || args.narg() < 2) {
				return LuaValue.NIL;
			}
			final String key = args.arg(2).optjstring("");
			LuaValue existing = line.opts.get(key);
			if (!existing.isnil()) {
				return existing;
			}
			final LuaValue data = args.narg() >= 3 ? args.arg(3) : LuaValue.valueOf("");
			if ("Opts".equals(key) || isDurField(key) || "Endings".equals(key)) {
				if (data.istable()) {
					line.opts.set(key, data);
					return data;
				}
				existing = data.isnil() ? new LuaTable() : valueFromField(key, NwctxtValue.parse(data.tojstring()), line);
			} else if ("Pos".equals(key) || "Pos2".equals(key)) {
				existing = data;
			} else {
				existing = data;
			}
			line.opts.set(key, existing);
			return existing;
		}
		case "AllNotePositions": {
			final ToolLine line = itemFor(args.arg1());
			return wrapNotePosIterator(line == null ? List.of() : allNotePositions(line));
		}
		case "NoteDurBase": {
			final ToolLine line = itemFor(args.arg1());
			return LuaValue.valueOf(noteDurBase(line, args.narg() >= 2 ? args.arg(2) : LuaValue.NIL));
		}
		case "NoteDots": {
			final ToolLine line = itemFor(args.arg1());
			return LuaValue.valueOf(noteDots(line, args.narg() >= 2 ? args.arg(2) : LuaValue.NIL));
		}
		default:
			return LuaValue.NIL;
		}
	}

	private static boolean isDurField(final String key) {
		return "Dur".equals(key) || "Dur2".equals(key);
	}

	private static boolean isNoteRestChord(final String objType) {
		return "Note".equals(objType) || "Chord".equals(objType) || "Rest".equals(objType)
				|| "RestChord".equals(objType);
	}

	private ToolLine itemFor(final LuaValue value) {
		if (value == null || !value.istable()) {
			return null;
		}
		return itemStates.get(value);
	}

	private Varargs itemGet(final LuaValue self, final Varargs args, final boolean numeric) {
		final ToolLine line = itemFor(self);
		if (line == null || args.narg() < 2) {
			return LuaValue.NIL;
		}
		LuaValue current = LuaValue.NIL;
		LuaValue table = line.opts;
		for (int i = 2; i <= args.narg(); i++) {
			final LuaValue key = args.arg(i);
			if (!table.istable()) {
				break;
			}
			current = table.get(key);
			if (current.isnil()) {
				return LuaValue.NIL;
			}
			table = current;
		}
		if (!numeric) {
			return current;
		}
		if (current.isnumber()) {
			return current;
		}
		if (current.isstring()) {
			try {
				return LuaValue.valueOf(Double.parseDouble(current.tojstring()));
			} catch (final NumberFormatException e) {
				return LuaValue.NIL;
			}
		}
		return LuaValue.NIL;
	}

	private String noteDurBase(final ToolLine line, final LuaValue durVoice) {
		final String field = durFieldName(durVoice);
		final LuaValue dur = line.opts.get(field);
		if (dur.isnil()) {
			return null;
		}
		if (dur.istable()) {
			final LuaTable table = dur.checktable();
			for (final String base : new String[] { "Whole", "Half", "4th", "8th", "16th", "32nd", "64th" }) {
				if (!table.get(base).isnil()) {
					return base;
				}
			}
			return null;
		}
		final String text = dur.tojstring();
		for (final String token : text.split(",")) {
			final String trimmed = token.trim();
			if (Set.of("Whole", "Half", "4th", "8th", "16th", "32nd", "64th").contains(trimmed)) {
				return trimmed;
			}
		}
		return null;
	}

	private int noteDots(final ToolLine line, final LuaValue durVoice) {
		final LuaValue dur = line.opts.get(durFieldName(durVoice));
		if (dur.istable()) {
			final LuaTable table = dur.checktable();
			if (!table.get("DblDotted").isnil()) {
				return 2;
			}
			if (!table.get("Dotted").isnil()) {
				return 1;
			}
			return 0;
		}
		if (dur.isstring()) {
			int dots = 0;
			for (final String token : dur.tojstring().split(",")) {
				if ("Dotted".equals(token.trim())) {
					dots = 1;
				} else if ("DblDotted".equals(token.trim())) {
					dots = 2;
				}
			}
			return dots;
		}
		return 0;
	}

	private static String durFieldName(final LuaValue durVoice) {
		if (durVoice == null || durVoice.isnil()) {
			return "Dur";
		}
		if (durVoice.isnumber()) {
			return durVoice.toint() == 2 ? "Dur2" : "Dur";
		}
		final String text = durVoice.tojstring();
		return "Dur2".equals(text) || "2".equals(text) ? "Dur2" : "Dur";
	}

	private ToolLine createLine(final String raw, final boolean level2) {
		String text = raw == null ? "" : raw.strip();
		if (!text.startsWith("|")) {
			text = "|" + text;
		}
		final NwctxtLine line = NwctxtLine.parse(text);
		return lineFromNwctxt(line, false);
	}

	private ToolLine lineFromNwctxt(final NwctxtLine line, final boolean fake) {
		final ToolLine item = new ToolLine();
		item.line = line;
		item.objType = line.getElementType();
		item.userType = line.getTag();
		item.fake = fake;
		item.opts = new LuaTable();
		for (final Map.Entry<String, NwctxtValue> entry : line.getFields().entrySet()) {
			item.originalKeys.add(entry.getKey());
			item.opts.set(entry.getKey(), valueFromField(entry.getKey(), entry.getValue(), item));
		}
		snapshot(item);
		return item;
	}

	private ToolLine createSyntheticLine(final String objType, final String userType, final LuaTable opts) {
		final ToolLine item = new ToolLine();
		item.line = new NwctxtLine(objType, userType);
		item.objType = objType;
		item.userType = userType;
		item.fake = false;
		item.opts = opts == null ? emptyOpts() : opts;
		for (final LuaValue key : item.opts.keys()) {
			if (key.isstring()) {
				item.originalKeys.add(key.tojstring());
			}
		}
		snapshot(item);
		return item;
	}

	private static LuaTable emptyOpts() {
		return new LuaTable();
	}

	private LuaTable wrapItem(final ToolLine item) {
		for (final Map.Entry<LuaValue, ToolLine> e : itemStates.entrySet()) {
			if (e.getValue() == item && e.getKey().istable()) {
				return (LuaTable) e.getKey();
			}
		}
		final LuaTable table = new LuaTable();
		final LuaTable meta = classMetatables.get("nwcItem");
		if (meta != null) {
			table.setmetatable(meta);
		}
		table.set("ID", "nwcItem");
		table.set("ObjType", item.objType);
		table.set("UserType", item.userType == null || item.userType.isEmpty() ? LuaValue.FALSE
				: LuaValue.valueOf(item.userType));
		table.set("Fake", LuaValue.valueOf(item.fake));
		table.set("Opts", item.opts);
		itemStates.put(table, item);
		item.wrapper = table;
		return table;
	}

	private void syncLine(final ToolLine item) {
		if (item.line == null || item.fake) {
			return;
		}
		if (item.wrapper != null && item.wrapper.get("Opts").istable()
				&& item.wrapper.get("Opts").checktable() != item.opts) {
			item.opts = item.wrapper.get("Opts").checktable();
		}
		final Set<String> currentKeys = new LinkedHashSet<>();
		for (final LuaValue key : item.opts.keys()) {
			if (key.isstring()) {
				currentKeys.add(key.tojstring());
			}
		}
		for (final String key : item.originalKeys) {
			final LuaValue value = item.opts.get(key);
			if (value.isnil()) {
				item.line.removeValue(key);
				item.snapshots.remove(key);
				continue;
			}
			final String snap = deepSnapshot(value);
			if (!snap.equals(item.snapshots.get(key))) {
				final NwctxtValue encoded = encodeField(key, value, item.line.getValue(key));
				if (encoded == null) {
					item.line.removeValue(key);
				} else {
					item.line.setValue(key, encoded);
				}
				item.snapshots.put(key, snap);
			}
		}
		for (final String key : currentKeys) {
			if (item.originalKeys.contains(key)) {
				continue;
			}
			final LuaValue value = item.opts.get(key);
			if (value.isnil()) {
				continue;
			}
			final NwctxtValue encoded = encodeField(key, value, null);
			if (encoded != null) {
				item.line.setValue(key, encoded);
				item.originalKeys.add(key);
				item.snapshots.put(key, deepSnapshot(value));
			}
		}
		item.originalKeys.removeIf(key -> item.line.getValue(key) == null);
	}

	private void snapshot(final ToolLine item) {
		item.snapshots.clear();
		for (final String key : item.originalKeys) {
			final LuaValue value = item.opts.get(key);
			if (!value.isnil()) {
				item.snapshots.put(key, deepSnapshot(value));
			}
		}
	}

	private String deepSnapshot(final LuaValue value) {
		if (value == null || value.isnil()) {
			return "nil";
		}
		if (value.isboolean()) {
			return "b:" + value.toboolean();
		}
		if (value.isnumber()) {
			return "n:" + value.todouble();
		}
		if (value.isstring()) {
			return "s:" + value.tojstring();
		}
		if (value.istable()) {
			final List<String> entries = new ArrayList<>();
			for (final LuaValue key : value.checktable().keys()) {
				final LuaValue v = value.get(key);
				entries.add(key.tojstring() + "=" + deepSnapshot(v));
			}
			entries.sort(String::compareTo);
			return "t:" + String.join(",", entries);
		}
		return value.typename() + ":" + value.tojstring();
	}

	private LuaValue valueFromField(final String key, final NwctxtValue value, final ToolLine owner) {
		if (isDurField(key)) {
			final LuaTable table = new LuaTable();
			for (final NwctxtValue.Item item : value.getItems()) {
				if (item instanceof final NwctxtValue.Scalar scalar) {
					table.set(scalar.text(), LuaValue.valueOf(""));
				} else if (item instanceof final NwctxtValue.Property property) {
					table.set(property.key(), scalarValue(property.value()));
				}
			}
			return table;
		}
		if ("Opts".equals(key) || "Endings".equals(key)) {
			return optGroupTable(value);
		}
		if ("Pos".equals(key) || "Pos2".equals(key)) {
			return posValue(value, owner);
		}
		if (value.getItems().size() == 1 && value.getItems().get(0) instanceof final NwctxtValue.Scalar scalar) {
			return scalarValue(scalar);
		}
		if (value.getProperty("Endings") != null) {
			return optGroupTable(value);
		}
		return optGroupTable(value);
	}

	private LuaTable optGroupTable(final NwctxtValue value) {
		final LuaTable table = new LuaTable();
		final LuaTable meta = classMetatables.get("nwcOptGroup");
		if (meta != null) {
			table.setmetatable(meta);
		}
		int index = 1;
		for (final NwctxtValue.Item item : value.getItems()) {
			if (item instanceof final NwctxtValue.Property property) {
				table.set(property.key(), scalarValue(property.value()));
			} else if (item instanceof final NwctxtValue.Scalar scalar) {
				if (scalar.text().isEmpty()) {
					continue;
				}
				if (NUMBER.matcher(scalar.text()).matches()) {
					table.set(index++, scalarValue(scalar));
				} else {
					table.set(scalar.text(), LuaValue.valueOf(""));
				}
			}
		}
		return table;
	}

	private LuaValue scalarValue(final NwctxtValue value) {
		if (value.getItems().size() == 1 && value.getItems().get(0) instanceof final NwctxtValue.Scalar scalar) {
			return scalarValue(scalar);
		}
		return LuaValue.valueOf(NwctxtWriter.write(value));
	}

	private LuaValue scalarValue(final NwctxtValue.Scalar scalar) {
		if (scalar.quoted()) {
			return LuaValue.valueOf(scalar.text());
		}
		final String text = scalar.text();
		if (text.isEmpty()) {
			return LuaValue.valueOf("");
		}
		if (NUMBER.matcher(text).matches()) {
			return LuaValue.valueOf(Double.parseDouble(text));
		}
		return LuaValue.valueOf(text);
	}

	private LuaValue posValue(final NwctxtValue value, final ToolLine owner) {
		final List<String> tokens = new ArrayList<>();
		for (final NwctxtValue.Item item : value.getItems()) {
			if (item instanceof final NwctxtValue.Scalar scalar) {
				tokens.add(scalar.text());
			} else if (item instanceof final NwctxtValue.Property property) {
				tokens.add(property.toNwctxt());
			}
		}
		if (tokens.size() == 1 && NUMBER.matcher(tokens.get(0)).matches()) {
			return LuaValue.valueOf(Double.parseDouble(tokens.get(0)));
		}
		final LuaTable list = new LuaTable();
		final LuaTable meta = classMetatables.get("nwcNotePosList");
		if (meta != null) {
			list.setmetatable(meta);
		}
		list.set("ID", "nwcNotePosList");
		int index = 1;
		for (final String token : tokens) {
			list.set(index++, wrapNotePos(parseNotePos(token)));
		}
		return list;
	}

	private NwctxtValue encodeField(final String key, final LuaValue value, final NwctxtValue oldValue) {
		if (value.isnil()) {
			return null;
		}
		if (isDurField(key)) {
			if (value.istable()) {
				return encodeDurTable(value.checktable(), oldValue);
			}
			return NwctxtValue.parse(NwctxtWriter.encodeString(value.tojstring()).isEmpty() ? "" : value.tojstring());
		}
		if ("Opts".equals(key)) {
			if (value.istable()) {
				return encodeGroup(value.checktable(), oldValue, false);
			}
			return NwctxtValue.parse(value.tojstring());
		}
		if ("Endings".equals(key)) {
			if (value.istable()) {
				return encodeGroup(value.checktable(), oldValue, true);
			}
			return NwctxtValue.parse(value.tojstring());
		}
		if ("Pos".equals(key) || "Pos2".equals(key)) {
			if (value.istable()) {
				return encodePosTable(value.checktable());
			}
			if (value.isnumber()) {
				return NwctxtValue.parse(numberText(value.todouble()));
			}
			return NwctxtValue.parse(value.tojstring());
		}
		if (value.isboolean()) {
			return NwctxtValue.parse(value.toboolean() ? "Y" : "N");
		}
		if (value.isnumber()) {
			return NwctxtValue.parse(numberText(value.todouble()));
		}
		if (value.isstring()) {
			final String text = value.tojstring();
			if (needsQuoting(key, text)) {
				return NwctxtValue.ofQuoted(text);
			}
			return NwctxtValue.parse(text);
		}
		if (value.istable()) {
			return encodeGroup(value.checktable(), oldValue, false);
		}
		return NwctxtValue.parse(value.tojstring());
	}

	private NwctxtValue encodeDurTable(final LuaTable table, final NwctxtValue oldValue) {
		final List<String> tokens = new ArrayList<>();
		final Set<String> seen = new HashSet<>();
		if (oldValue != null) {
			for (final NwctxtValue.Item item : oldValue.getItems()) {
				final String key = item instanceof final NwctxtValue.Property p ? p.key()
						: item instanceof final NwctxtValue.Scalar s ? s.text() : null;
				if (key != null && !table.get(key).isnil()) {
					tokens.add(durToken(key, table.get(key)));
					seen.add(key);
				}
			}
		}
		final List<String> remaining = new ArrayList<>();
		for (final LuaValue k : table.keys()) {
			if (!k.isstring()) {
				continue;
			}
			final String key = k.tojstring();
			if (!seen.contains(key) && !table.get(key).isnil()) {
				remaining.add(key);
			}
		}
		Collections.sort(remaining);
		for (final String key : remaining) {
			tokens.add(durToken(key, table.get(key)));
		}
		return tokens.isEmpty() ? null : NwctxtValue.parse(String.join(",", tokens));
	}

	private static String durToken(final String key, final LuaValue value) {
		if (value.isnil() || value.isboolean() && !value.toboolean() || value.isstring() && value.tojstring().isEmpty()) {
			return key;
		}
		return key + "=" + scalarToken(value);
	}

	private NwctxtValue encodeGroup(final LuaTable table, final NwctxtValue oldValue, final boolean scalarKeys) {
		final List<String> tokens = new ArrayList<>();
		final Set<String> seen = new HashSet<>();
		if (oldValue != null) {
			for (final NwctxtValue.Item item : oldValue.getItems()) {
				if (item instanceof final NwctxtValue.Property p) {
					if (seen.add(p.key()) && !table.get(p.key()).isnil()) {
						tokens.add(groupToken(p.key(), table.get(p.key()), scalarKeys));
					}
				} else if (item instanceof final NwctxtValue.Scalar s) {
					if (seen.add(s.text()) && !table.get(s.text()).isnil()) {
						tokens.add(s.text());
					}
				}
			}
		}
		final List<String> remaining = new ArrayList<>();
		for (final LuaValue k : table.keys()) {
			if (!k.isstring()) {
				continue;
			}
			final String key = k.tojstring();
			if (!seen.contains(key) && !table.get(key).isnil()) {
				remaining.add(key);
			}
		}
		Collections.sort(remaining);
		for (final String key : remaining) {
			tokens.add(groupToken(key, table.get(key), scalarKeys));
		}
		return tokens.isEmpty() ? NwctxtValue.parse("") : NwctxtValue.parse(String.join(",", tokens));
	}

	private static String groupToken(final String key, final LuaValue value, final boolean scalarKeys) {
		if (value.isboolean()) {
			return value.toboolean() ? key : key + "=N";
		}
		if (value.isnumber()) {
			return key + "=" + numberText(value.todouble());
		}
		if (value.isstring()) {
			final String s = value.tojstring();
			if (s.isEmpty()) {
				return key;
			}
			if (scalarKeys) {
				return key;
			}
			if (needsTokenQuoting(s)) {
				return key + "=" + NwctxtWriter.encodeString(s);
			}
			return key + "=" + s;
		}
		return key + "=" + value.tojstring();
	}

	private NwctxtValue encodePosTable(final LuaTable table) {
		final List<String> tokens = new ArrayList<>();
		for (int i = 1; i <= table.length(); i++) {
			final LuaValue v = table.get(i);
			if (v.istable()) {
				tokens.add(notePosToken(v));
			} else {
				tokens.add(v.tojstring());
			}
		}
		if (tokens.isEmpty()) {
			for (final LuaValue key : table.keys()) {
				final LuaValue v = table.get(key);
				if (!v.isnil()) {
					tokens.add(v.istable() ? notePosToken(v) : v.tojstring());
				}
			}
		}
		return tokens.isEmpty() ? null : NwctxtValue.parse(String.join(",", tokens));
	}

	private String notePosToken(final LuaValue value) {
		if (value.istable() && !value.get("Position").isnil()) {
			return notePosTokenFromFields(value.checktable());
		}
		final NotePosState pos = notePosStates.get(value);
		if (pos == null) {
			return value.tojstring();
		}
		return pos.toToken();
	}

	private String notePosTokenFromFields(final LuaTable table) {
		final StringBuilder sb = new StringBuilder();
		final LuaValue acc = table.get("Accidental");
		if (!acc.isnil()) {
			sb.append(acc.tojstring());
		}
		sb.append(numberText(table.get("Position").optdouble(0)));
		if (table.get("Tied").optboolean(false)) {
			sb.append('^');
		}
		return sb.toString();
	}

	private static boolean needsQuoting(final String key, final String text) {
		if (TEXT_FIELDS.contains(key)) {
			return true;
		}
		return needsTokenQuoting(text);
	}

	private static boolean needsTokenQuoting(final String text) {
		if (text == null) {
			return false;
		}
		for (int i = 0; i < text.length(); i++) {
			final char c = text.charAt(i);
			if (c == ',' || c == '|' || c == '"' || c == '\\' || c == '=' || Character.isWhitespace(c)) {
				return true;
			}
		}
		return false;
	}

	private static String scalarToken(final LuaValue value) {
		if (value.isnumber()) {
			return numberText(value.todouble());
		}
		if (value.isstring()) {
			final String s = value.tojstring();
			return needsTokenQuoting(s) ? NwctxtWriter.encodeString(s) : s;
		}
		if (value.isboolean()) {
			return value.toboolean() ? "Y" : "N";
		}
		return value.tojstring();
	}

	private static String numberText(final double value) {
		if (value == Math.rint(value) && Math.abs(value) < 1e15) {
			return Long.toString((long) value);
		}
		return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
	}

	// -- note positions / play context ------------------------------------

	private NotePosState parseNotePos(final String token) {
		final NotePosState result = new NotePosState();
		final String clean = token == null ? "" : token.trim();
		final Matcher m = NOTE_POS.matcher(clean);
		if (m.matches()) {
			result.accidental = m.group("accidental");
			result.position = Float.parseFloat(m.group("position"));
			final String extra = m.group("extra");
			result.tied = extra != null && extra.indexOf('^') >= 0;
			result.courtesy = extra != null && extra.indexOf(')') >= 0;
		} else {
			try {
				result.position = Float.parseFloat(clean);
			} catch (final NumberFormatException e) {
				result.position = 0;
			}
		}
		return result;
	}

	private LuaTable wrapNotePos(final NotePosState state) {
		final LuaTable table = new LuaTable();
		final LuaTable meta = classMetatables.get("nwcNotePos");
		if (meta != null) {
			table.setmetatable(meta);
		}
		table.set("ID", "nwcNotePos");
		table.set("Position", LuaValue.valueOf(state.position));
		table.set("Accidental", state.accidental == null ? LuaValue.NIL : LuaValue.valueOf(state.accidental));
		table.set("Notehead", LuaValue.valueOf(state.notehead == null ? "o" : state.notehead));
		table.set("Tied", LuaValue.valueOf(state.tied));
		table.set("Color", state.color == null ? LuaValue.NIL : LuaValue.valueOf(state.color));
		notePosStates.put(table, state);
		return table;
	}

	private LuaTable wrapNotePosListFromText(final String text) {
		final LuaTable list = new LuaTable();
		final LuaTable meta = classMetatables.get("nwcNotePosList");
		if (meta != null) {
			list.setmetatable(meta);
		}
		list.set("ID", "nwcNotePosList");
		int index = 1;
		if (text != null && !text.isBlank()) {
			for (final String token : text.split(",")) {
				list.set(index++, wrapNotePos(parseNotePos(token)));
			}
		}
		return list;
	}

	private Varargs wrapNotePosIterator(final List<NotePosState> positions) {
		final int[] index = { 0 };
		return new VarArgFunction() {
			@Override
			public Varargs invoke(final Varargs args) {
				if (index[0] >= positions.size()) {
					return LuaValue.NIL;
				}
				return wrapNotePos(positions.get(index[0]++));
			}
		};
	}

	private List<NotePosState> allNotePositions(final ToolLine item) {
		final List<NotePosState> result = new ArrayList<>();
		collectPositions(item.opts.get("Pos"), result);
		collectPositions(item.opts.get("Pos2"), result);
		result.sort((a, b) -> Float.compare(a.position, b.position));
		return result;
	}

	private void collectPositions(final LuaValue value, final List<NotePosState> result) {
		if (value.isnil()) {
			return;
		}
		if (value.isnumber()) {
			final NotePosState pos = new NotePosState();
			pos.position = (float) value.todouble();
			result.add(pos);
			return;
		}
		if (value.isstring()) {
			final String text = value.tojstring();
			if (!text.isBlank()) {
				for (final String token : text.split(",")) {
					result.add(parseNotePos(token));
				}
			}
			return;
		}
		if (value.istable()) {
			if (notePosStates.containsKey(value)) {
				result.add(notePosStates.get(value));
				return;
			}
			final LuaTable table = value.checktable();
			for (int i = 1; i <= table.length(); i++) {
				final LuaValue v = table.get(i);
				if (v.istable() && notePosStates.containsKey(v)) {
					result.add(notePosStates.get(v));
				} else if (v.istable()) {
					final LuaTable t = v.checktable();
					if (!t.get("Position").isnil()) {
						final NotePosState p = new NotePosState();
						p.position = (float) t.get("Position").optdouble(0);
						final LuaValue acc = t.get("Accidental");
						p.accidental = acc.isnil() || !acc.isstring() ? null : acc.tojstring();
						p.tied = t.get("Tied").optboolean(false);
						result.add(p);
					}
				} else if (v.isnumber() || v.isstring()) {
					collectPositions(v, result);
				}
			}
		}
	}

	private Varargs notePosCall(final String method, final Varargs args) {
		final NotePosState pos = notePosStates.get(args.arg1());
		switch (method) {
		case "new":
			return wrapNotePos(parseNotePos(args.arg1().optjstring("")));
		case "GetAccidentalPitchOffset":
			return LuaValue.valueOf(pos == null ? 0 : accidentalOffset(pos.accidental));
		case "GetNoteName":
			if (pos == null) {
				return LuaValue.valueOf("");
			}
			final String clefName = args.arg(2).optjstring("Treble");
			final ClefType type = ClefType.of(clefName);
			final Clef clef = new Clef();
			clef.setType(type == null ? ClefType.TREBLE : type);
			return LuaValue.valueOf(String.valueOf(clef.getNoteName(pos.position)));
		case "WriteUsing":
			if (pos != null && args.narg() >= 2 && args.arg(2).isfunction()) {
				args.arg(2).call(LuaValue.valueOf(pos.toToken()));
			}
			return LuaValue.NIL;
		case "__tostring":
			return LuaValue.valueOf(pos == null ? "" : pos.toToken());
		default:
			return LuaValue.NIL;
		}
	}

	private Varargs notePosListCall(final String method, final Varargs args) {
		switch (method) {
		case "new":
			return wrapNotePosListFromText(args.arg1().optjstring(""));
		case "WriteUsing":
			if (args.narg() >= 2 && args.arg(2).isfunction()) {
				args.arg(2).call(LuaValue.valueOf(optListText(args.arg1().checktable())));
			}
			return LuaValue.NIL;
		case "__tostring":
			return LuaValue.valueOf(optListText(args.arg1().checktable()));
		default:
			return LuaValue.NIL;
		}
	}

	private Varargs optGroupCall(final String method, final Varargs args) {
		switch (method) {
		case "new":
			return wrapOptGroup(args.arg1().optjstring(""));
		case "WriteUsing":
			if (args.narg() >= 2 && args.arg(2).isfunction()) {
				args.arg(2).call(LuaValue.valueOf(groupText(args.arg1().checktable())));
			}
			return LuaValue.NIL;
		case "__tostring":
			return LuaValue.valueOf(groupText(args.arg1().checktable()));
		default:
			return LuaValue.NIL;
		}
	}

	private LuaTable wrapOptGroup(final String text) {
		final LuaTable table = optGroupTable(NwctxtValue.parse(text == null ? "" : text));
		final LuaTable meta = classMetatables.get("nwcOptGroup");
		if (meta != null) {
			table.setmetatable(meta);
		}
		return table;
	}

	private String groupText(final LuaTable table) {
		final List<String> tokens = new ArrayList<>();
		for (final LuaValue key : table.keys()) {
			if (key.isstring() && !"ID".equals(key.tojstring())) {
				tokens.add(groupToken(key.tojstring(), table.get(key), false));
			}
		}
		return String.join(",", tokens);
	}

	private Varargs optListCall(final String method, final Varargs args) {
		switch (method) {
		case "new":
			return wrapOptList(args.arg1().optjstring(""));
		case "Find": {
			final LuaTable table = args.arg1().checktable();
			final String wanted = args.arg(2).tojstring();
			for (int i = 1; i <= table.length(); i++) {
				if (wanted.equals(table.get(i).tojstring())) {
					return LuaValue.valueOf(i);
				}
			}
			return LuaValue.FALSE;
		}
		case "WriteUsing":
			if (args.narg() >= 2 && args.arg(2).isfunction()) {
				args.arg(2).call(LuaValue.valueOf(optListText(args.arg1().checktable())));
			}
			return LuaValue.NIL;
		case "__tostring":
			return LuaValue.valueOf(optListText(args.arg1().checktable()));
		default:
			return LuaValue.NIL;
		}
	}

	private LuaTable wrapOptList(final String text) {
		final LuaTable table = new LuaTable();
		final LuaTable meta = classMetatables.get("nwcOptList");
		if (meta != null) {
			table.setmetatable(meta);
		}
		table.set("ID", "nwcOptList");
		int index = 1;
		if (text != null && !text.isBlank()) {
			for (final String part : text.split(",")) {
				final String token = part.trim();
				if (NUMBER.matcher(token).matches()) {
					table.set(index++, LuaValue.valueOf(Double.parseDouble(token)));
				} else {
					table.set(index++, LuaValue.valueOf(decodeText(token)));
				}
			}
		}
		return table;
	}

	private String optListText(final LuaTable table) {
		final List<String> parts = new ArrayList<>();
		for (int i = 1; i <= table.length(); i++) {
			final LuaValue v = table.get(i);
			parts.add(v.isnumber() ? numberText(v.todouble()) : scalarToken(v));
		}
		return String.join(",", parts);
	}

	// -- nwcPlayContext ---------------------------------------------------

	private final class PlayContextState {
		Clef clef = new Clef();
		KeySignature key = new KeySignature();
		KeySignature runKey = new KeySignature();
		int transposition;
		int barNum = 1;
		int nextBarNum = 1;
		boolean pendingBarIncrement;
		boolean slur;
		final List<String> ties = new ArrayList<>();
		final List<String> tieTokens = new ArrayList<>();
	}

	private Varargs playContextCall(final String method, final Varargs args) {
		switch (method) {
		case "new": {
			if (!itemLevelSet) {
				itemLevel = 2;
			}
			final PlayContextState state = new PlayContextState();
			final LuaTable table = new LuaTable();
			final LuaTable meta = classMetatables.get("nwcPlayContext");
			if (meta != null) {
				table.setmetatable(meta);
			}
			table.set("ID", "nwcPlayContext");
			table.set("Clef", "Treble");
			table.set("ClefOctave", "");
			table.set("Key", keyTable(state.key));
			table.set("KeyTonic", "C");
			table.set("RunKey", keyTable(state.runKey));
			table.set("Ties", new LuaTable());
			table.set("Transposition", 0);
			table.set("Slur", LuaValue.FALSE);
			table.set("NextBarNum", 1);
			table.set("PendingBarIncrement", LuaValue.FALSE);
			table.set("SeenFirstEnding", LuaValue.FALSE);
			table.set("Ending1Context", LuaValue.NIL);
			playStates.put(table, state);
			return table;
		}
		case "put": {
			final PlayContextState state = playStates.get(args.arg1());
			final ToolLine item = itemFor(args.arg(2));
			if (state != null && item != null) {
				playPut(state, args.arg1().checktable(), item);
			}
			return LuaValue.NIL;
		}
		case "FindTieIndex": {
			final PlayContextState state = playStates.get(args.arg1());
			if (state == null) {
				return LuaValue.FALSE;
			}
			final String spec = tieSpecArg(args.arg(2));
			for (int i = 0; i < state.tieTokens.size(); i++) {
				if (state.tieTokens.get(i).equals(spec)) {
					state.tieTokens.remove(i);
					return LuaValue.valueOf(i + 1);
				}
			}
			return LuaValue.FALSE;
		}
		case "GetBarNum": {
			final PlayContextState state = playStates.get(args.arg1());
			return LuaValue.valueOf(state == null ? 1 : state.barNum);
		}
		case "GetNoteAccidental": {
			final PlayContextState state = playStates.get(args.arg1());
			return LuaValue.valueOf(state == null ? "" : noteAccidental(state, args.arg(2)));
		}
		case "GetNoteMidiPitch": {
			final PlayContextState state = playStates.get(args.arg1());
			return LuaValue.valueOf(state == null ? 60 : noteMidiPitch(state, args.arg(2)));
		}
		case "GetNoteName": {
			final PlayContextState state = playStates.get(args.arg1());
			return LuaValue.valueOf(state == null ? "C" : noteName(state, args.arg(2)));
		}
		case "GetOctaveShift": {
			final PlayContextState state = playStates.get(args.arg1());
			return LuaValue.valueOf(state == null ? 0 : state.clef.getOctaveShift().getShift() / 12);
		}
		case "GetPlayPitchShift": {
			final PlayContextState state = playStates.get(args.arg1());
			return LuaValue.valueOf(state == null ? 0 : state.transposition);
		}
		case "GetScientificPitchOctave": {
			final PlayContextState state = playStates.get(args.arg1());
			final int midi = state == null ? 60 : noteMidiPitch(state, args.arg(2));
			return LuaValue.valueOf(midi / 12 - 1);
		}
		case "__tostring":
			return LuaValue.valueOf("nwcPlayContext");
		default:
			return LuaValue.NIL;
		}
	}

	private LuaTable keyTable(final KeySignature key) {
		final LuaTable table = new LuaTable();
		for (final char c : new char[] { 'A', 'B', 'C', 'D', 'E', 'F', 'G' }) {
			table.set(String.valueOf(c), LuaValue.valueOf(key.get(c).getAlteration()));
		}
		return table;
	}

	private void playPut(final PlayContextState state, final LuaTable wrapper, final ToolLine item) {
		final String type = item.objType;
		switch (type) {
		case "Clef": {
			final String t = item.opts.get("Type").optjstring("Treble");
			final ClefType ct = ClefType.of(t);
			state.clef.setType(ct == null ? ClefType.TREBLE : ct);
			final String oct = item.opts.get("OctaveShift").optjstring("None");
			final ClefOctaveShift shift = ClefOctaveShift.of(oct);
			state.clef.setOctaveShift(shift == null ? ClefOctaveShift.NONE : shift);
			wrapper.set("Clef", t);
			wrapper.set("ClefOctave", oct);
			break;
		}
		case "Key": {
			final KeySignature key = new KeySignature();
			final LuaValue sig = item.opts.get("Signature");
			if (!sig.isnil()) {
				for (final String token : sig.tojstring().split(",")) {
					final String t = token.trim();
					if (t.length() >= 2) {
						final char letter = Character.toUpperCase(t.charAt(0));
						final Accidental acc = Accidental.of(t.substring(1));
						if (acc != null) {
							key.set(letter, acc);
						}
					}
				}
			}
			final String tonic = item.opts.get("Tonic").optjstring("");
			if (!tonic.isEmpty()) {
				try {
					key.setTonic(Tonic.valueOf(tonic));
				} catch (final IllegalArgumentException e) {
					// ignore
				}
			}
			state.key = key;
			state.runKey = copyKey(key);
			wrapper.set("Key", keyTable(key));
			wrapper.set("RunKey", keyTable(state.runKey));
			break;
		}
		case "Bar":
			state.barNum++;
			state.nextBarNum++;
			state.runKey = copyKey(state.key);
			state.ties.clear();
			state.tieTokens.clear();
			break;
		case "Instrument":
			state.transposition = item.opts.get("Trans").optint(0);
			break;
		case "Note":
		case "Chord":
		case "RestChord": {
			state.ties.clear();
			state.tieTokens.clear();
			for (final NotePosState pos : allNotePositions(item)) {
				if (pos.accidental != null && !pos.accidental.isEmpty()) {
					final Accidental acc = Accidental.of(pos.accidental);
					if (acc != null) {
						state.runKey.set(state.clef.getNoteName(pos.position), acc);
					}
				}
				if (pos.tied) {
					state.tieTokens.add(pos.toTieSpec());
				}
			}
			wrapper.set("RunKey", keyTable(state.runKey));
			break;
		}
		default:
			break;
		}
	}

	private static KeySignature copyKey(final KeySignature source) {
		final KeySignature copy = new KeySignature(source);
		return copy;
	}

	private NotePosState notePosArg(final LuaValue value) {
		if (value != null && value.istable() && !value.get("Position").isnil()) {
			final LuaTable t = value.checktable();
			final NotePosState s = new NotePosState();
			s.position = (float) t.get("Position").optdouble(0);
			final LuaValue acc = t.get("Accidental");
			s.accidental = acc.isnil() || !acc.isstring() ? null : acc.tojstring();
			s.tied = t.get("Tied").optboolean(false);
			return s;
		}
		final NotePosState state = notePosStates.get(value);
		if (state != null) {
			return state;
		}
		return parseNotePos(value.optjstring("0"));
	}

	private String tieSpecArg(final LuaValue value) {
		final NotePosState state = notePosStates.get(value);
		if (state != null) {
			return state.toTieSpec();
		}
		if (value.isstring()) {
			return value.tojstring();
		}
		return notePosArg(value).toTieSpec();
	}

	private String noteAccidental(final PlayContextState state, final LuaValue value) {
		final NotePosState pos = notePosArg(value);
		if (pos.accidental != null && !pos.accidental.isEmpty()) {
			return pos.accidental;
		}
		final Accidental acc = state.runKey.get(state.clef.getNoteName(pos.position));
		return accidentalChar(acc);
	}

	private int noteMidiPitch(final PlayContextState state, final LuaValue value) {
		final NotePosState pos = notePosArg(value);
		final char noteName = state.clef.getNoteName(pos.position);
		final int alteration;
		if (pos.accidental != null && !pos.accidental.isEmpty()) {
			alteration = accidentalOffset(pos.accidental);
		} else {
			alteration = state.runKey.get(noteName).getAlteration();
		}
		return state.clef.calculateMidiNote(pos.position, alteration) + state.transposition;
	}

	private String noteName(final PlayContextState state, final LuaValue value) {
		final NotePosState pos = notePosArg(value);
		return String.valueOf(state.clef.getNoteName(pos.position));
	}

	private static String accidentalChar(final Accidental acc) {
		if (acc == null) {
			return "";
		}
		return switch (acc) {
		case NATURAL -> "n";
		case SHARP -> "#";
		case FLAT -> "b";
		case DOUBLE_SHARP -> "x";
		case DOUBLE_FLAT -> "v";
		};
	}

	// -- loading documents ------------------------------------------------

	private ToolFile loadDocument(final NwctxtDocument doc, final boolean fileMode) {
		final ToolFile file = new ToolFile();
		file.header = doc.getHeader();
		file.footer = doc.getFooter();
		file.clipMode = !fileMode;
		ToolStaff current = null;
		for (final NwctxtLine line : doc.getLines()) {
			final String type = line.getElementType();
			if ("AddStaff".equals(type)) {
				current = new ToolStaff();
				file.staffs.add(current);
				final ToolLine item = lineFromNwctxt(line, false);
				current.addStaff = item;
				current.metadata.add(item);
				continue;
			}
			if (current == null) {
				final ToolLine item = lineFromNwctxt(line, false);
				file.fileLines.add(item);
				switch (type) {
				case "Editor" -> file.editor = item;
				case "SongInfo" -> file.songInfo = item;
				case "PgSetup" -> file.pgSetup = item;
				case "PgMargins" -> file.pgMargins = item;
				case "Font" -> file.fonts.add(item);
				default -> {
				}
				}
				continue;
			}
			if (isStaffMetadata(type)) {
				final ToolLine item = lineFromNwctxt(line, false);
				current.metadata.add(item);
				switch (type) {
				case "StaffProperties":
					if (current.staffProperties == null) {
						current.staffProperties = item;
					} else {
						// merge missing fields into the exposed StaffProperties wrapper
						for (final Map.Entry<String, NwctxtValue> e : item.line.getFields().entrySet()) {
							if (current.staffProperties.opts.get(e.getKey()).isnil()) {
								current.staffProperties.opts.set(e.getKey(),
										valueFromField(e.getKey(), e.getValue(), current.staffProperties));
							}
						}
						snapshot(current.staffProperties);
					}
					break;
				case "StaffInstrument":
					current.staffInstrument = item;
					break;
				case "Lyrics":
					current.lyrics = item;
					break;
				default:
					if (type.startsWith("Lyric")) {
						current.lyricLines.add(item);
					}
					break;
				}
			} else {
				current.itemLines.add(lineFromNwctxt(line, false));
			}
		}
		if (file.staffs.isEmpty()) {
			final ToolStaff staff = new ToolStaff();
			file.staffs.add(staff);
		}
		final int active = doc.getSelection() == null ? 0 : doc.getSelection().getActiveStaff();
		file.activeStaff = clamp(active, 0, file.staffs.size() - 1);
		if (doc.getSelection() != null && !doc.getSelection().isEmpty()) {
			file.selectionStart = doc.getSelection().getStart() + 1;
			file.selectionEnd = doc.getSelection().getEnd() + 1;
		} else {
			file.selectionStart = 1;
			final ToolStaff activeStaff = file.staffs.get(file.activeStaff);
			file.selectionEnd = activeStaff.itemLines.size();
		}
		ensureFileMetadata(file);
		for (final ToolStaff staff : file.staffs) {
			// generate wrappers lazily; ensure StaffProperties exists when absent
			if (staff.staffProperties == null) {
				staff.staffProperties = createSyntheticLine("StaffProperties", null, emptyOpts());
			}
			if (staff.staffInstrument == null) {
				staff.staffInstrument = createSyntheticLine("StaffInstrument", null, emptyOpts());
			}
			if (staff.lyrics == null) {
				staff.lyrics = createSyntheticLine("Lyrics", null, emptyOpts());
			}
		}
		return file;
	}

	private static boolean isStaffMetadata(final String type) {
		return switch (type) {
		case "AddStaff", "StaffProperties", "StaffInstrument", "Lyrics", "Lyric1", "Lyric2", "Lyric3", "Lyric4",
				"Lyric5", "Lyric6", "Lyric7", "Lyric8" -> true;
		default -> false;
		};
	}

	private static int clamp(final int value, final int min, final int max) {
		return Math.max(min, Math.min(max, value));
	}

	// -- internal state classes -------------------------------------------

	private final class ToolFile {
		String header;
		String footer;
		boolean clipMode;
		final List<ToolLine> fileLines = new ArrayList<>();
		ToolLine editor;
		ToolLine songInfo;
		ToolLine pgSetup;
		ToolLine pgMargins;
		final List<ToolLine> fonts = new ArrayList<>();
		final List<ToolStaff> staffs = new ArrayList<>();
		int activeStaff;
		int selectionStart = 1;
		int selectionEnd;
	}

	private final class ToolStaff {
		LuaTable wrapper;
		ToolLine addStaff;
		ToolLine staffProperties;
		ToolLine staffInstrument;
		ToolLine lyrics;
		final List<ToolLine> lyricLines = new ArrayList<>();
		final List<ToolLine> metadata = new ArrayList<>();
		List<ToolLine> itemLines = new ArrayList<>();
	}

	private final class ToolLine {
		NwctxtLine line;
		String objType;
		String userType;
		boolean fake;
		LuaTable opts;
		LuaTable wrapper;
		final List<String> originalKeys = new ArrayList<>();
		final Map<String, String> snapshots = new HashMap<>();
	}

	private static final class NotePosState {
		float position;
		String accidental;
		String notehead = "o";
		boolean tied;
		boolean courtesy;
		Integer color;

		String toToken() {
			final StringBuilder sb = new StringBuilder();
			if (accidental != null && !accidental.isEmpty()) {
				sb.append(accidental);
			}
			sb.append(numberText(position));
			if (tied) {
				sb.append('^');
			}
			if (courtesy) {
				sb.append(')');
			}
			return sb.toString();
		}

		String toTieSpec() {
			return (accidental == null ? "" : accidental) + numberText(position);
		}
	}
}
