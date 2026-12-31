/*
 * This file is part of Macchiato.
 *
 * Macchiato is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3 of the License.
 *
 * Macchiato is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Macchiato.  If not, see <http://www.gnu.org/licenses/>.
 */
package net.cadrian.macchiatogui.script;

import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.function.Function;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LoadState;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.compiler.LuaC;
import org.luaj.vm2.lib.Bit32Lib;
import org.luaj.vm2.lib.PackageLib;
import org.luaj.vm2.lib.StringLib;
import org.luaj.vm2.lib.TableLib;
import org.luaj.vm2.lib.VarArgFunction;
import org.luaj.vm2.lib.jse.JseBaseLib;
import org.luaj.vm2.lib.jse.JseMathLib;
import org.slf4j.Logger;

import net.cadrian.macchiatogui.script.host.LuaHostBridge;
import net.cadrian.macchiatogui.script.host.ScriptHosts;

/**
 * Builds the sandboxed Lua 5.2 environment exposed to NWC scripts.
 */
final class LuaEnvironment {

	static final String VERSION = "2.751";
	static final String VERSION_TEXT = "2.75a";
	static final String VERSION_KEY = "2.75.1";
	static final String VERSION_DATE = "20161207";

	private LuaEnvironment() {
	}

	static Globals create(final ScriptHosts hosts, final LuaTimeoutGuard guard, final Logger logger) {
		return create(hosts, guard, logger, null);
	}

	static Globals create(final ScriptHosts hosts, final LuaTimeoutGuard guard, final Logger logger,
			final LuaHostBridge bridge) {
		final Globals globals = new Globals();
		globals.load(new JseBaseLib());
		globals.load(new PackageLib());
		globals.load(new Bit32Lib());
		globals.load(new TableLib());
		globals.load(new StringLib());
		globals.load(new JseMathLib());
		LoadState.install(globals);
		LuaC.install(globals);
		globals.load(guard);

		globals.STDOUT = new PrintStream(new LoggerOutputStream(logger), true, StandardCharsets.UTF_8);
		globals.STDERR = globals.STDOUT;

		// NWC's documented environment excludes OS/JVM/file/package/debug access.
		for (final String forbidden : new String[] { "io", "os", "debug", "package", "require", "dofile", "loadfile",
				"load", "loadstring", "collectgarbage" }) {
			globals.set(forbidden, LuaValue.NIL);
		}

		StringBuilderLib.install(globals, globals);
		final ReferenceFactory references = new ReferenceFactory(bridge);
		installNwc(globals, hosts, logger, bridge, references);
		installNwcDraw(globals, bridge, references);
		installNwcUi(globals, bridge);
		installNwcPlay(globals, hosts, bridge, references);
		return globals;
	}

	static Globals createTool(final ScriptHosts hosts, final LuaTimeoutGuard guard, final Logger logger,
			final LuaHostBridge bridge) {
		final Globals globals = new Globals();
		globals.load(new JseBaseLib());
		globals.load(new PackageLib());
		globals.load(new Bit32Lib());
		globals.load(new TableLib());
		globals.load(new StringLib());
		globals.load(new JseMathLib());
		LoadState.install(globals);
		LuaC.install(globals);
		globals.load(guard);
		final PrintStream stdout = new PrintStream(new ToolOutput(logger, bridge), true, StandardCharsets.UTF_8);
		globals.STDOUT = stdout;
		globals.STDERR = stdout;
		for (final String forbidden : new String[] { "io", "os", "debug", "package", "require", "dofile", "loadfile",
				"load", "loadstring", "collectgarbage" }) {
			globals.set(forbidden, LuaValue.NIL);
		}
		StringBuilderLib.install(globals, globals);
		installToolNwc(globals);
		installToolApi(globals, bridge);
		return globals;
	}

	private static void installToolNwc(final Globals globals) {
		final LuaTable nwc = new LuaTable();
		nwc.set("VERSION", VERSION);
		nwc.set("VERSIONDATE", VERSION_DATE);
		nwc.set("VERSIONTEXT", VERSION_TEXT);
		nwc.set("VERSIONKEY", VERSION_KEY);
		nwc.set("txt", NwcTxtTables.create());
		nwc.set("isset", fn(args -> LuaValue.valueOf(!args.arg1().get(args.arg(2)).isnil())));
		nwc.set("rawget", fn(args -> args.arg1().rawget(args.arg(2))));
		nwc.set("debug", fn(args -> LuaValue.NIL));
		nwc.set("memusage", fn(args -> LuaValue.valueOf(0)));
		nwc.set("churnCount", fn(args -> LuaValue.valueOf(0)));
		nwc.set("churnRate", fn(args -> LuaValue.valueOf(0)));
		globals.set("nwc", nwc);
	}

	private static void installToolApi(final Globals globals, final LuaHostBridge bridge) {
		if (bridge == null) {
			return;
		}
		final LuaTable nwcut = new LuaTable();
		nwcut.set("status", LuaValue.ZERO);
		for (final String name : new String[] { "loadFile", "setlevel", "items", "getitem", "writeline", "write",
				"warn", "encodeText", "decodeText", "prompt", "msgbox", "askbox", "clock", "nwcversion", "objtyp",
				"ClassifyLine", "ClassifyObjType", "ClassifyOptTag", "GetAccidentalOffset", "GetClefStdCenterTone",
				"GetOffsetAccidental", "typeOf", "getprop", "CaptureOptData" }) {
			nwcut.set(name, bridged(bridge, "nwcut." + name));
		}
		final LuaTable constants = new LuaTable();
		constants.set("ltyp_FormatHeader", 1);
		constants.set("ltyp_Comment", 2);
		constants.set("ltyp_Object", 3);
		constants.set("ltyp_Error", 4);
		constants.set("objtyp_FileProperty", 1);
		constants.set("objtyp_StaffProperty", 2);
		constants.set("objtyp_StaffLyric", 3);
		constants.set("objtyp_StaffNotation", 4);
		constants.set("objtyp_Error", 5);
		constants.set("opt_Raw", "raw");
		constants.set("opt_Num", "number");
		constants.set("opt_Text", "text");
		constants.set("opt_List", "list");
		constants.set("opt_Associative", "assoc");
		constants.set("opt_NotePos", "notepos");
		constants.set("mode_ClipText", 1);
		constants.set("mode_FileText", 2);
		constants.set("rc_Success", 0);
		constants.set("rc_Error", 1);
		constants.set("rc_Report", 99);
		nwcut.set("const", constants);
		globals.set("nwcut", nwcut);

		installToolClass(globals, bridge, "nwcFile", new String[] { "new" },
				new String[] { "load", "forSelection", "getSelection", "setSelection", "save", "__tostring" });
		installToolClass(globals, bridge, "nwcStaff", new String[] { "new" }, new String[] { "add", "save", "__tostring" });
		installToolClass(globals, bridge, "nwcItem", new String[] { "new" },
				new String[] { "AllNotePositions", "ContainsNotes", "Get", "GetNum", "GetUserType", "HasDuration", "Is",
						"IsFake", "IsNoteRestChord", "NoteDots", "NoteDurBase", "Provide", "Set", "WriteUsing",
						"__tostring" });
		installToolClass(globals, bridge, "nwcNotePos", new String[] { "new" },
				new String[] { "GetAccidentalPitchOffset", "GetNoteName", "WriteUsing", "__tostring" });
		installToolClass(globals, bridge, "nwcNotePosList", new String[] { "new" },
				new String[] { "WriteUsing", "__tostring" });
		installToolClass(globals, bridge, "nwcOptGroup", new String[] { "new" },
				new String[] { "WriteUsing", "__tostring" });
		installToolClass(globals, bridge, "nwcOptList", new String[] { "new" },
				new String[] { "Find", "WriteUsing", "__tostring" });
		installToolClass(globals, bridge, "nwcPlayContext", new String[] { "new" },
				new String[] { "put", "FindTieIndex", "GetBarNum", "GetNoteAccidental", "GetNoteMidiPitch",
						"GetNoteName", "GetOctaveShift", "GetPlayPitchShift", "GetScientificPitchOctave",
						"__tostring" });
	}

	private static void installToolClass(final Globals globals, final LuaHostBridge bridge, final String className,
			final String[] staticMethods, final String[] methods) {
		final LuaTable methodTable = new LuaTable();
		for (final String method : methods) {
			methodTable.set(method, bridged(bridge, "tool." + className + "." + method));
		}
		final LuaTable metatable = new LuaTable();
		metatable.set("__index", fn(args -> {
			final LuaValue self = args.arg1();
			final LuaValue key = args.arg(2);
			final LuaValue method = methodTable.get(key);
			if (!method.isnil()) {
				return method;
			}
			final LuaValue raw = self.rawget(key);
			if (raw.isnil() && "ID".equals(key.tojstring())) {
				return LuaValue.valueOf(className);
			}
			return raw;
		}));
		final LuaValue tostringMethod = methodTable.get("__tostring");
		if (!tostringMethod.isnil()) {
			metatable.set("__tostring", tostringMethod);
		}
		final LuaTable clazz = new LuaTable();
		clazz.set("ID", className);
		for (final String method : staticMethods) {
			if ("new".equals(method)) {
				clazz.set("new", bridged(bridge, "tool." + className + ".new"));
			} else {
				clazz.set(method, bridged(bridge, "tool." + className + "." + method));
			}
		}
		globals.set(className, clazz);
		bridge.call("tool.registerClass", LuaValue.varargsOf(new LuaValue[] { LuaValue.valueOf(className), metatable }));
	}

	private static final class ToolOutput extends OutputStream {
		private final Logger logger;
		private final LuaHostBridge bridge;
		private final StringBuilder line = new StringBuilder();

		ToolOutput(final Logger logger, final LuaHostBridge bridge) {
			this.logger = logger;
			this.bridge = bridge;
		}

		@Override
		public synchronized void write(final int b) {
			if (b == '\n') {
				flushLine();
			} else if (b != '\r') {
				line.append((char) b);
			}
		}

		@Override
		public synchronized void write(final byte[] b, final int off, final int len) {
			for (int i = 0; i < len; i++) {
				write(Byte.toUnsignedInt(b[off + i]));
			}
		}

		@Override
		public synchronized void flush() {
			if (line.length() > 0) {
				flushLine();
			}
		}

		private void flushLine() {
			if (line.length() == 0) {
				return;
			}
			final String text = line.toString();
			line.setLength(0);
			if (bridge != null) {
				bridge.call("nwcut.printline", LuaValue.valueOf(text));
			} else {
				logger.debug("{}", text);
			}
		}
	}

	private static void installNwc(final Globals globals, final ScriptHosts hosts, final Logger logger,
			final LuaHostBridge bridge, final ReferenceFactory references) {
		final LuaTable nwc = new LuaTable();
		nwc.set("VERSION", VERSION);
		nwc.set("VERSIONDATE", VERSION_DATE);
		nwc.set("VERSIONTEXT", VERSION_TEXT);
		nwc.set("VERSIONKEY", VERSION_KEY);
		nwc.set("txt", NwcTxtTables.create());
		nwc.set("ntnidx", references.create("ntnidx"));
		nwc.set("drawpos", references.create("drawpos"));
		nwc.set("hasTypeface", fn(args -> bridge != null ? bridge.call("nwc.hasTypeface", args)
				: LuaValue.valueOf(hasTypeface(hosts, args.arg1().optjstring("")))));
		nwc.set("isset", fn(args -> LuaValue.valueOf(!args.arg1().get(args.arg(2)).isnil())));
		nwc.set("rawget", fn(args -> args.arg1().rawget(args.arg(2))));
		nwc.set("getRunContext", fn(args -> bridge != null ? bridge.call("nwc.getRunContext", args)
				: LuaValue.varargsOf(new LuaValue[] { LuaValue.valueOf("init"), LuaValue.NIL })));
		nwc.set("debug", fn(args -> {
			final StringBuilder message = new StringBuilder();
			for (int i = 1; i <= args.narg(); i++) {
				if (i > 1) {
					message.append(' ');
				}
				message.append(args.arg(i).tojstring());
			}
			logger.debug("nwc.debug: {}", message);
			return LuaValue.NIL;
		}));
		nwc.set("memusage", fn(args -> LuaValue.valueOf(0)));
		nwc.set("churnCount", fn(args -> LuaValue.valueOf(0)));
		nwc.set("churnRate", fn(args -> LuaValue.valueOf(0)));

		final LuaTable toolbox = new LuaTable();
		toolbox.set("genSigName", fn(args -> {
			if (bridge != null) {
				return bridge.call("nwc.toolbox.genSigName", args);
			}
			final String type = args.arg1().optjstring("");
			return LuaValue.valueOf(hosts != null && hosts.toolbox() != null ? hosts.toolbox().genSigName(type)
					: type);
		}));
		toolbox.set("drawStaffSigLabel", fn(args -> {
			if (bridge != null) {
				return bridge.call("nwc.toolbox.drawStaffSigLabel", args);
			}
			final String label = args.arg1().optjstring("");
			return LuaValue.valueOf(
					hosts != null && hosts.toolbox() != null ? hosts.toolbox().drawStaffSigLabel(label) : 0);
		}));
		nwc.set("toolbox", toolbox);
		globals.set("nwc", nwc);
	}

	private static void installNwcDraw(final Globals globals, final LuaHostBridge bridge,
			final ReferenceFactory references) {
		final LuaTable draw = new LuaTable();
		draw.set("user", references.create("drawpos"));
		for (final String name : new String[] { "calcTextSize", "getAspectRatio", "getFontSize", "getFontStyle",
				"getMicrons", "getPageCounter", "getPageMargin", "getPageSetup", "getSongInfo", "getStaffProp",
				"getSystemCounter", "getTarget", "getTypeface", "intersectBeam", "isAutoInsert", "isDrawing",
				"isHidden", "setFont", "setFontClass", "setFontSize", "setFontStyle", "setTypeface", "alignText",
				"barSegment", "bezier", "curve", "ellipse", "hintline", "line", "lineBy", "moveBy", "moveTo",
				"getPageRect", "opaqueMode", "rectangle", "roundRect", "setPen", "setWhiteout", "strokeText", "text",
				"width", "xyPos", "beginPath", "closeFigure", "endPath" }) {
			draw.set(name, bridge != null ? bridged(bridge, "nwcdraw." + name) : unavailable("nwcdraw." + name));
		}
		globals.set("nwcdraw", draw);
	}

	private static void installNwcUi(final Globals globals, final LuaHostBridge bridge) {
		final LuaTable ui = new LuaTable();
		for (final String name : new String[] { "askbox", "msgbox", "prompt", "fontdlg" }) {
			ui.set(name, bridge != null ? bridged(bridge, "nwcui." + name) : unavailable("nwcui." + name));
		}
		globals.set("nwcui", ui);
	}

	private static void installNwcPlay(final Globals globals, final ScriptHosts hosts, final LuaHostBridge bridge,
			final ReferenceFactory references) {
		final LuaTable play = new LuaTable();
		final double ppq = hosts != null && hosts.playback() != null ? hosts.playback().getPpq() : 480;
		final double max = hosts != null && hosts.playback() != null ? hosts.playback().getMaxSppOffset() : 480 * 30;
		play.set("PPQ", LuaValue.valueOf(ppq));
		play.set("MAXSPPOFFSET", LuaValue.valueOf(max));
		play.set("user", references.create("ntnidx"));
		for (final String name : new String[] { "calcDurLength", "getBarLength", "getChannel", "getClef",
				"getNoteNumber", "getNoteVelocity", "getPerfStyle", "getPort", "getTimeSig", "getTransposition",
				"midi", "note" }) {
			play.set(name,
					bridge != null ? bridged(bridge, "nwcplay." + name) : unavailable("nwcplay." + name));
		}
		globals.set("nwcplay", play);
	}

	private static LuaValue bridged(final LuaHostBridge bridge, final String name) {
		return fn(args -> bridge.call(name, args));
	}

	private static final class ReferenceFactory {

		private static final String[] METHODS = { "find", "reset", "objType", "objProp", "propTable", "userType",
				"userProp", "noteCount", "notePos", "notePitchPos", "durationBase", "noteDurBase", "isBeamed",
				"isDotted", "isGrace", "isLyricPos", "isMelisma", "isMute", "isSlurIn", "isSlurOut", "isSplitVoice",
				"isTieIn", "isTieOut", "isCresc", "isDecresc", "articulationCount", "isAccented", "isMarcato",
				"isStaccatissimo", "isStaccato", "isTenuto", "isTriplet", "stemDir", "staffPos", "sppOffset",
				"indexOffset", "xyAnchor", "xyTimeslot", "xyRight", "xyNoteHead", "xyNoteAccidental",
				"xyStemAnchor", "xyStemTip", "xyAlignAnchor", "xyLyric", "lyricSyllable", "syllableCounter", "isAutoInsert",
				"isHidden", "barCounter", "width" };

		private final LuaHostBridge bridge;
		private final LuaTable methods = new LuaTable();
		private final LuaTable metatable = new LuaTable();

		ReferenceFactory(final LuaHostBridge bridge) {
			this.bridge = bridge;
			for (final String method : METHODS) {
				methods.set(method, fn(args -> bridge != null ? bridge.call("ref." + method, args)
						: LuaValue.NIL));
			}
			methods.set("new", fn(args -> {
				final LuaValue self = args.arg1();
				final String kind = self.istable() ? self.get("_kind").optjstring("ntnidx") : "ntnidx";
				return create(kind);
			}));
			metatable.set("__index", methods);
			metatable.set("__tostring", fn(args -> LuaValue.valueOf(args.arg1().get("_kind").optjstring("ref"))));
			metatable.set("__lt", fn(args -> bridge != null ? bridge.call("ref.lt", args)
					: LuaValue.FALSE));
			metatable.set("__le", fn(args -> bridge != null ? bridge.call("ref.le", args)
					: LuaValue.FALSE));
		}

		LuaValue create(final String kind) {
			final LuaTable reference = new RefTable(bridge);
			reference.set("_kind", kind);
			reference.setmetatable(metatable);
			final int id = nextId++;
			reference.set("_id", id);
			if (bridge != null) {
				bridge.call("ref.create", LuaValue.varargsOf(new LuaValue[] { LuaValue.valueOf(id),
						LuaValue.valueOf(kind) }));
			}
			return reference;
		}

		private int nextId;

	}

	/**
	 * LuaJ 3.0.1 compares a table against a number by calling the table's
	 * numeric lt_b/gt_b overloads, which the stock LuaTable does not route
	 * through the __lt/__le metamethods. NWC scripts commonly write
	 * {@code idx > 0}; handle those mixed comparisons through the bridge index.
	 */
	private static final class RefTable extends LuaTable {

		private static final long serialVersionUID = 1L;
		private final LuaHostBridge bridge;

		RefTable(final LuaHostBridge bridge) {
			this.bridge = bridge;
		}

		private int index() {
			if (bridge == null) {
				return 0;
			}
			return bridge.call("ref.index", this).arg1().optint(0);
		}

		@Override
		public boolean lt_b(final int rhs) {
			return index() < rhs;
		}

		@Override
		public boolean lt_b(final double rhs) {
			return index() < rhs;
		}

		@Override
		public boolean gt_b(final int rhs) {
			return index() > rhs;
		}

		@Override
		public boolean gt_b(final double rhs) {
			return index() > rhs;
		}

		@Override
		public boolean lteq_b(final int rhs) {
			return index() <= rhs;
		}

		@Override
		public boolean lteq_b(final double rhs) {
			return index() <= rhs;
		}

		@Override
		public boolean gteq_b(final int rhs) {
			return index() >= rhs;
		}

		@Override
		public boolean gteq_b(final double rhs) {
			return index() >= rhs;
		}

	}

	private static boolean hasTypeface(final ScriptHosts hosts, final String typeface) {
		return hosts != null && hosts.drawing() != null && hosts.drawing().hasTypeface(typeface);
	}

	private static LuaValue unavailable(final String name) {
		return fn(args -> {
			throw new LuaError(name + " is not available in the Phase 2 init context");
		});
	}

	private static LuaValue fn(final Function<Varargs, Varargs> function) {
		return new VarArgFunction() {
			@Override
			public Varargs invoke(final Varargs args) {
				return function.apply(args);
			}
		};
	}

	private static final class LoggerOutputStream extends OutputStream {

		private final Logger logger;
		private final StringBuilder line = new StringBuilder();

		LoggerOutputStream(final Logger logger) {
			this.logger = logger;
		}

		@Override
		public synchronized void write(final int b) {
			if (b == '\n') {
				flushLine();
			} else if (b != '\r') {
				line.append((char) b);
			}
		}

		@Override
		public synchronized void write(final byte[] b, final int off, final int len) {
			for (int i = 0; i < len; i++) {
				write(Byte.toUnsignedInt(b[off + i]));
			}
		}

		@Override
		public synchronized void flush() {
			if (line.length() > 0) {
				flushLine();
			}
		}

		private void flushLine() {
			if (line.length() > 0) {
				logger.debug("lua: {}", line);
				line.setLength(0);
			}
		}

	}

}
