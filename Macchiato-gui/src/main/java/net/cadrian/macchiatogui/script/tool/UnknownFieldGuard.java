/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.script.tool;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.cadrian.macchiatogui.nwc.parser.NwctxtDocument;
import net.cadrian.macchiatogui.nwc.parser.NwctxtLine;
import net.cadrian.macchiatogui.nwc.parser.NwctxtValue;
import net.cadrian.macchiatogui.nwc.parser.NwctxtWriter;

/**
 * Compares tool input/output nwctxt and rejects any change to unknown tags or
 * unknown fields while allowing unchanged unknown data to round-trip.
 */
public final class UnknownFieldGuard {

	public record Violation(String message) {
	}

	private static final Set<String> KNOWN_TYPES = Set.of("Editor", "SongInfo", "PgSetup", "PgMargins", "Font",
			"AddStaff", "StaffProperties", "StaffInstrument", "Lyrics", "Lyric1", "Lyric2", "Lyric3", "Lyric4",
			"Lyric5", "Lyric6", "Lyric7", "Lyric8", "Clef", "Key", "TimeSig", "Note", "Chord", "Rest", "RestChord",
			"Bar", "MultiRestBar", "RestMultiBar", "Dynamic", "DynamicVariance", "Tempo", "TempoVariance", "Text",
			"Ending", "Flow", "Marker", "MPC", "Boundary", "SustainPedal", "Instrument", "User", "Spacer",
			"PerformanceStyle");

	private static final Set<String> KNOWN_OPTS = new java.util.HashSet<>(java.util.List.of("Stem", "Beam", "Slur",
			"Tie", "StemLength", "XNoteSpace", "ExtraDotSpace", "XDotSpace", "XAccSpace", "ExtraAccidentalSpace",
			"NoLegerLines", "NoteheadColor", "NoteColor", "HeadColor", "Notehead", "NoteheadType", "Lyric", "Muted",
			"ArticulationsOnStem", "Crescendo", "Diminuendo", "Velocity", "Volume", "VertOffset", "HideRest",
			"HideStart", "ExtraDotSpacing", "ExtraNoteSpace", "Grace", "TieDir", "SlurDir", "HairPin",
			"Articulation", "Accent", "Staccato", "Tenuto", "Staccatissimo", "Marcato", "NoteheadShape",
			"TieDirection", "SlurDirection"));

	private static final Set<String> KNOWN_FIELDS = Set.of("ActiveStaff", "Align", "AllowLayering", "ArticulationsOnStem",
			"Author", "Bank", "BarNumbers", "Base", "Bold", "Bottom", "BoundaryBottom", "BoundaryTop", "CaretIndex",
			"CaretPos", "Channel", "CharSet", "ClosedBracket", "Color", "Comments", "Controller", "Copyright1",
			"Copyright2", "Device", "Dur", "Dur2", "Duration", "DurationPadding", "DynVel", "EndingBar", "Endings",
			"ExtendLastSystem", "Font", "Group", "Italic", "Justify", "JustifyVertically", "Label", "LabelAbbr",
			"LayeredLowerVoiceDotPlacement", "Left", "Lines", "Lower", "LowerVoiceDotPlacement", "Lyricist", "Mirror",
			"Muted", "Name", "NewPage", "NotationTypeface", "NumBars", "OctaveShift", "Offset", "Opts", "PageNumbers",
			"Patch", "Pause", "PitchBendRange", "Placement", "Pos", "Pos2", "PrintOnce", "PrintSystemSepMark",
			"ProportionallyScaleStaffFonts", "Repeat", "Right", "Scale", "SendBankSelect", "SendPatch", "Signature",
			"Size", "StaffLabels", "StaffSize", "StartingBar", "Status", "StereoPan", "Style", "SweepRes", "SysBreak",
			"SystemConnections", "Target", "Tempo", "Text", "TimeRes", "Title", "TitlePage", "Tonic", "Top", "Trans",
			"Type", "Typeface", "Upper", "Visibility", "Visible", "Volume", "WhenHidden", "Wide", "Width",
			"WithNextStaff", "XBarCnt", "Zoom");

	private UnknownFieldGuard() {
	}

	public static Violation check(final String inputText, final String outputText) {
		final NwctxtDocument input;
		final NwctxtDocument output;
		try {
			input = NwctxtDocument.parse(inputText);
			output = NwctxtDocument.parse(outputText);
		} catch (final RuntimeException e) {
			return new Violation("Invalid nwctxt output: " + e.getMessage());
		}
		final List<Token> inputTokens = collect(input);
		final List<Token> outputTokens = collect(output);
		final Map<String, Integer> inputCounts = new LinkedHashMap<>();
		for (final Token token : inputTokens) {
			inputCounts.merge(token.key, 1, Integer::sum);
		}
		final Map<String, Integer> outputCounts = new LinkedHashMap<>();
		for (final Token token : outputTokens) {
			outputCounts.merge(token.key, 1, Integer::sum);
		}
		for (final Token token : inputTokens) {
			final int expected = inputCounts.get(token.key);
			final int actual = outputCounts.getOrDefault(token.key, 0);
			if (actual < expected) {
				final boolean stillPresent = actual > 0;
				return new Violation(token.describe(stillPresent ? "changed" : "removed"));
			}
		}
		for (final Token token : outputTokens) {
			final int expected = inputCounts.getOrDefault(token.key, 0);
			final int actual = outputCounts.get(token.key);
			if (actual > expected) {
				return new Violation(token.describe(expected > 0 ? "changed" : "added"));
			}
		}
		return null;
	}

	private static List<Token> collect(final NwctxtDocument document) {
		final List<Token> result = new ArrayList<>();
		int lineNumber = 0;
		for (final NwctxtLine line : document.getLines()) {
			lineNumber++;
			final String type = line.getElementType();
			if (!KNOWN_TYPES.contains(type)) {
				result.add(new Token("tag|" + NwctxtWriter.write(line), lineNumber, type, null,
						NwctxtWriter.write(line)));
				continue;
			}
			if ("User".equals(type)) {
				// User object fields are plugin-defined and intentionally extensible.
				continue;
			}
			for (final Map.Entry<String, NwctxtValue> entry : line.getFields().entrySet()) {
				final String fieldName = entry.getKey();
				if (!KNOWN_FIELDS.contains(fieldName)) {
					final String raw = NwctxtWriter.write(entry.getValue());
					result.add(new Token("field|" + type + "|" + fieldName + "|" + raw, lineNumber, type,
							fieldName, raw));
				} else if ("Opts".equals(fieldName)) {
					for (final NwctxtValue.Item item : entry.getValue().getItems()) {
						final String optKey;
						final String optRaw;
						if (item instanceof final NwctxtValue.Property property) {
							optKey = property.key();
							optRaw = NwctxtWriter.write(property.value());
						} else if (item instanceof final NwctxtValue.Scalar scalar) {
							optKey = scalar.text();
							optRaw = "";
						} else {
							continue;
						}
						if (!KNOWN_OPTS.contains(optKey)) {
							result.add(new Token("opt|" + type + "|Opts." + optKey + "|" + optRaw, lineNumber, type,
									"Opts." + optKey, optRaw));
						}
					}
				}
			}
		}
		return result;
	}

	private record Token(String key, int lineNumber, String type, String field, String raw) {
		String describe(final String action) {
			if (field == null) {
				return "Unknown tag '" + type + "' at input line " + lineNumber + " was " + action
						+ " (raw line: " + raw + ")";
			}
			return "Unknown field '" + field + "' on '" + type + "' at input line " + lineNumber + " was "
					+ action + " (value: " + raw + ")";
		}
	}
}
