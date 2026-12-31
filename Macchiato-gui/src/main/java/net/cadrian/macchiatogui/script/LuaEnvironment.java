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
		installNwc(globals, hosts, logger);
		installNwcDraw(globals);
		installNwcUi(globals);
		installNwcPlay(globals, hosts);
		return globals;
	}

	private static void installNwc(final Globals globals, final ScriptHosts hosts, final Logger logger) {
		final LuaTable nwc = new LuaTable();
		nwc.set("VERSION", VERSION);
		nwc.set("VERSIONDATE", VERSION_DATE);
		nwc.set("VERSIONTEXT", VERSION_TEXT);
		nwc.set("VERSIONKEY", VERSION_KEY);
		nwc.set("txt", NwcTxtTables.create());
		nwc.set("ntnidx", referenceTable("ntnidx"));
		nwc.set("drawpos", referenceTable("drawpos"));
		nwc.set("hasTypeface", fn(args -> LuaValue.valueOf(hasTypeface(hosts, args.arg1().optjstring("")))));
		nwc.set("isset", fn(args -> LuaValue.valueOf(!args.arg1().get(args.arg(2)).isnil())));
		nwc.set("rawget", fn(args -> args.arg1().rawget(args.arg(2))));
		nwc.set("getRunContext", fn(args -> LuaValue.varargsOf(new LuaValue[] { LuaValue.valueOf("init"),
				LuaValue.NIL })));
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
			final String type = args.arg1().optjstring("");
			return LuaValue.valueOf(hosts != null && hosts.toolbox() != null ? hosts.toolbox().genSigName(type)
					: type);
		}));
		toolbox.set("drawStaffSigLabel", fn(args -> {
			final String label = args.arg1().optjstring("");
			return LuaValue.valueOf(
					hosts != null && hosts.toolbox() != null ? hosts.toolbox().drawStaffSigLabel(label) : 0);
		}));
		nwc.set("toolbox", toolbox);
		globals.set("nwc", nwc);
	}

	private static void installNwcDraw(final Globals globals) {
		final LuaTable draw = new LuaTable();
		draw.set("user", referenceTable("drawpos"));
		for (final String name : new String[] { "calcTextSize", "getAspectRatio", "getFontSize", "getFontStyle",
				"getMicrons", "getPageCounter", "getPageMargin", "getPageSetup", "getSongInfo", "getStaffProp",
				"getSystemCounter", "getTarget", "getTypeface", "intersectBeam", "isAutoInsert", "isDrawing",
				"isHidden", "setFont", "setFontClass", "setFontSize", "setFontStyle", "setTypeface", "alignText",
				"barSegment", "bezier", "curve", "ellipse", "hintline", "line", "lineBy", "moveBy", "moveTo",
				"getPageRect", "opaqueMode", "rectangle", "roundRect", "setPen", "setWhiteout", "strokeText", "text",
				"width", "xyPos", "beginPath", "closeFigure", "endPath" }) {
			draw.set(name, unavailable("nwcdraw." + name));
		}
		globals.set("nwcdraw", draw);
	}

	private static void installNwcUi(final Globals globals) {
		final LuaTable ui = new LuaTable();
		for (final String name : new String[] { "askbox", "msgbox", "prompt", "fontdlg" }) {
			ui.set(name, unavailable("nwcui." + name));
		}
		globals.set("nwcui", ui);
	}

	private static void installNwcPlay(final Globals globals, final ScriptHosts hosts) {
		final LuaTable play = new LuaTable();
		final double ppq = hosts != null && hosts.playback() != null ? hosts.playback().getPpq() : 480;
		final double max = hosts != null && hosts.playback() != null ? hosts.playback().getMaxSppOffset() : 480 * 30;
		play.set("PPQ", LuaValue.valueOf(ppq));
		play.set("MAXSPPOFFSET", LuaValue.valueOf(max));
		play.set("user", referenceTable("ntnidx"));
		for (final String name : new String[] { "calcDurLength", "getBarLength", "getChannel", "getClef",
				"getNoteNumber", "getNoteVelocity", "getPerfStyle", "getPort", "getTimeSig", "getTransposition",
				"midi", "note" }) {
			play.set(name, unavailable("nwcplay." + name));
		}
		globals.set("nwcplay", play);
	}

	private static LuaValue referenceTable(final String name) {
		final LuaTable reference = new LuaTable();
		reference.set("new", fn(args -> referenceTable(name)));
		final LuaTable metatable = new LuaTable();
		metatable.set("__tostring", fn(args -> LuaValue.valueOf(name)));
		reference.setmetatable(metatable);
		return reference;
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
