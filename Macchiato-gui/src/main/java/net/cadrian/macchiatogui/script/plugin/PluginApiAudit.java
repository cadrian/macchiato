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
package net.cadrian.macchiatogui.script.plugin;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lightweight API-surface audit used to initialize the
 * {@code NWC 2.75a compatible} plugin manager checkbox. Unknown API references
 * are reported and leave the plugin user-overridable.
 */
public final class PluginApiAudit {

	public record Result(boolean compatible, List<String> issues) {
	}

	private static final Pattern API = Pattern.compile(
			"\\b(nwc|nwcdraw|nwcui|nwcplay|nwcut|nwcItem|nwcFile|nwcStaff|nwcNotePos|nwcNotePosList|nwcOptGroup|nwcOptList|nwcPlayContext|StringBuilder)\\s*[.:]\\s*([A-Za-z_][A-Za-z0-9_]*)");
	private static final Pattern FORBIDDEN = Pattern
			.compile("(?<![.:A-Za-z0-9_])(io|os|debug|package|require|dofile|loadfile)\\s*[.(]");
	private static final Map<String, String> ALLOWED = buildAllowed();

	private PluginApiAudit() {
	}

	public static Result audit(final String source) {
		final String code = stripCommentsAndStrings(source == null ? "" : source);
		final List<String> issues = new ArrayList<>();
		final Matcher matcher = API.matcher(code);
		while (matcher.find()) {
			final String root = matcher.group(1);
			final String member = matcher.group(2);
			final String allowed = ALLOWED.get(root);
			if (allowed == null || !allowed.contains("|" + member + "|")) {
				issues.add("unsupported API " + root + "." + member);
			}
		}
		final Matcher forbidden = FORBIDDEN.matcher(code);
		while (forbidden.find()) {
			final String name = forbidden.group(1);
			if ("debug".equals(name)) {
				issues.add("unsupported API debug (sandboxed)");
			} else {
				issues.add("unsupported global " + name + " (sandboxed)");
			}
		}
		return new Result(issues.isEmpty(), issues);
	}

	private static Map<String, String> buildAllowed() {
		final Map<String, String> result = new LinkedHashMap<>();
		result.put("nwc", set("VERSIONDATE", "VERSION", "VERSIONTEXT", "VERSIONKEY", "txt", "ntnidx", "drawpos",
				"getRunContext", "hasTypeface", "isset", "rawget", "memusage", "churnCount", "churnRate", "debug",
				"toolbox"));
		result.put("nwcdraw", set("user", "calcTextSize", "getAspectRatio", "getFontSize", "getFontStyle",
				"getMicrons", "getPageCounter", "getPageMargin", "getPageSetup", "getSongInfo", "getStaffProp",
				"getSystemCounter", "getTarget", "getTypeface", "intersectBeam", "isAutoInsert", "isDrawing",
				"isHidden", "setFont", "setFontClass", "setFontSize", "setFontStyle", "setTypeface", "alignText",
				"barSegment", "bezier", "curve", "ellipse", "hintline", "line", "lineBy", "moveBy", "moveTo",
				"getPageRect", "opaqueMode", "rectangle", "roundRect", "setPen", "setWhiteout", "strokeText", "text",
				"width", "xyPos", "beginPath", "closeFigure", "endPath"));
		result.put("nwcui", set("askbox", "msgbox", "prompt", "fontdlg"));
		result.put("nwcplay", set("PPQ", "MAXSPPOFFSET", "user", "calcDurLength", "getBarLength", "getChannel",
				"getClef", "getNoteNumber", "getNoteVelocity", "getPerfStyle", "getPort", "getTimeSig",
				"getTransposition", "midi", "note"));
		result.put("nwcut", set("loadFile", "setlevel", "items", "getitem", "writeline", "write", "warn", "status",
				"encodeText", "decodeText", "prompt", "msgbox", "askbox", "clock", "nwcversion", "objtyp", "getprop", "CaptureOptData",
				"ClassifyLine", "ClassifyObjType", "ClassifyOptTag", "GetAccidentalOffset", "GetClefStdCenterTone",
				"GetOffsetAccidental", "typeOf", "const"));
		result.put("nwcItem", set("new"));
		result.put("nwcFile", set("new"));
		result.put("nwcStaff", set("new"));
		result.put("nwcNotePos", set("new"));
		result.put("nwcNotePosList", set("new"));
		result.put("nwcOptGroup", set("new"));
		result.put("nwcOptList", set("new"));
		result.put("nwcPlayContext", set("new"));
		result.put("StringBuilder", set("new", "Writer"));
		return result;
	}

	private static String set(final String... names) {
		return "|" + String.join("|", names) + "|";
	}

	private static String stripCommentsAndStrings(final String source) {
		final StringBuilder result = new StringBuilder(source.length());
		int i = 0;
		while (i < source.length()) {
			final char c = source.charAt(i);
			if (c == '-' && i + 1 < source.length() && source.charAt(i + 1) == '-') {
				if (i + 3 < source.length() && source.charAt(i + 2) == '[' && source.charAt(i + 3) == '[') {
					final int end = source.indexOf("]]", i + 4);
					i = end < 0 ? source.length() : end + 2;
				} else {
					while (i < source.length() && source.charAt(i) != '\n') {
						i++;
					}
				}
				result.append(' ');
			} else if (c == '"' || c == '\'') {
				final char quote = c;
				i++;
				while (i < source.length()) {
					final char sc = source.charAt(i++);
					if (sc == '\\' && i < source.length()) {
						i++;
					} else if (sc == quote) {
						break;
					}
				}
				result.append(' ');
			} else {
				result.append(c);
				i++;
			}
		}
		return result.toString();
	}

}
