/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.nwc.parser;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Articulation;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.BarStyle;
import net.cadrian.macchiatogui.nwc.model.BeamPosition;
import net.cadrian.macchiatogui.nwc.model.Boundary;
import net.cadrian.macchiatogui.nwc.model.BoundaryStyle;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.ClefOctaveShift;
import net.cadrian.macchiatogui.nwc.model.ClefType;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Dynamics;
import net.cadrian.macchiatogui.nwc.model.EndingBar;
import net.cadrian.macchiatogui.nwc.model.InstrumentChange;
import net.cadrian.macchiatogui.nwc.model.KeySignature;
import net.cadrian.macchiatogui.nwc.model.LyricsAlignment;
import net.cadrian.macchiatogui.nwc.model.LyricsPlacement;
import net.cadrian.macchiatogui.nwc.model.MultiRestBar;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.NoteheadShape;
import net.cadrian.macchiatogui.nwc.model.PageSetup;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.RestChord;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.SlurDirection;
import net.cadrian.macchiatogui.nwc.model.SongInfo;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.StaffInstrument;
import net.cadrian.macchiatogui.nwc.model.StaffProperties;
import net.cadrian.macchiatogui.nwc.model.StemDirection;
import net.cadrian.macchiatogui.nwc.model.SustainPedal;
import net.cadrian.macchiatogui.nwc.model.Tempo;
import net.cadrian.macchiatogui.nwc.model.Text;
import net.cadrian.macchiatogui.nwc.model.TextJustify;
import net.cadrian.macchiatogui.nwc.model.TextPlacement;
import net.cadrian.macchiatogui.nwc.model.TieDirection;
import net.cadrian.macchiatogui.nwc.model.TimeSig;
import net.cadrian.macchiatogui.nwc.model.TimeSignature;
import net.cadrian.macchiatogui.nwc.model.Tonic;
import net.cadrian.macchiatogui.nwc.model.TupletPosition;
import net.cadrian.macchiatogui.nwc.model.UserObject;
import net.cadrian.macchiatogui.nwc.model.UserObjectClass;
import net.cadrian.macchiatogui.nwc.model.Visibility;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

/**
 * Serializes the current model to a lossless line-level nwctxt document for
 * user-tool clip/file input. Unknown model data is naturally absent, but every
 * modeled property used by user tools is represented.
 */
public final class NwctxtModelWriter {

	private NwctxtModelWriter() {
	}

	public static NwctxtDocument write(final Score score) {
		final String header = score.getHeader() == null || score.getHeader().isBlank()
				|| !score.getHeader().startsWith("NoteWorthyComposer") ? "NoteWorthyComposer(2.751)"
						: score.getHeader();
		final NwctxtDocument doc = new NwctxtDocument(header, "NoteWorthyComposer-End");
		writeEditor(doc, score);
		writeSongInfo(doc, score.getProperties().getSongInfo());
		writePageSetup(doc, score.getProperties().getPageSetup());
		for (int i = 0; i < score.getStaffCount(); i++) {
			writeStaff(doc, score.getStaff(i));
		}
		return doc;
	}

	public static String writeText(final Score score) {
		return NwctxtWriter.write(write(score));
	}

	private static final java.util.Set<String> MODEL_TYPES = java.util.Set.of("Editor", "SongInfo", "PgSetup",
			"PgMargins", "Font", "AddStaff", "StaffProperties", "StaffInstrument", "Lyrics", "Lyric1", "Lyric2",
			"Lyric3", "Lyric4", "Lyric5", "Lyric6", "Lyric7", "Lyric8", "Bar", "Boundary", "Chord", "Clef", "Dynamic",
			"DynamicVariance", "Ending", "Flow", "Instrument", "Key", "Marker", "MPC", "Note", "PerformanceStyle", "Rest",
			"RestChord", "RestMultiBar", "SustainPedal", "Tempo", "TempoVariance", "Text", "TimeSig", "User");

	/**
	 * Remove lines whose element type the model parser does not support, so a
	 * user tool can still update the supported model items while unknown lines
	 * survive in the nwctxt text/safety check.
	 */
	public static String stripUnsupportedLines(final String text) {
		if (text == null) {
			return null;
		}
		final StringBuilder result = new StringBuilder();
		for (final String line : text.replace("\r", "").split("\n", -1)) {
			if (line.startsWith("!")) {
				result.append(line).append('\n');
			} else if (line.startsWith("|")) {
				final String withoutPipe = line.substring(1);
				final int end = withoutPipe.indexOf('|');
				final String type = end < 0 ? withoutPipe : withoutPipe.substring(0, end);
				if (MODEL_TYPES.contains(type)) {
					result.append(line).append('\n');
				}
			}
		}
		return result.toString();
	}

	private static void writeEditor(final NwctxtDocument doc, final Score score) {
		final var editor = score.getProperties().getEditor();
		if (editor.getActiveStaff() == 0 && editor.getCaretIndex() == 0 && editor.getCaretPos() == 0) {
			return;
		}
		final NwctxtLine line = new NwctxtLine("Editor");
		if (editor.getActiveStaff() != 0) {
			line.setScalar("ActiveStaff", Integer.toString(editor.getActiveStaff()));
		}
		if (editor.getCaretIndex() != 0) {
			line.setScalar("CaretIndex", Integer.toString(editor.getCaretIndex()));
		}
		if (editor.getCaretPos() != 0) {
			line.setScalar("CaretPos", Integer.toString(editor.getCaretPos()));
		}
		doc.getLines().add(line);
	}

	private static void writeSongInfo(final NwctxtDocument doc, final SongInfo info) {
		final NwctxtLine line = new NwctxtLine("SongInfo");
		putString(line, "Title", info.getTitle());
		putString(line, "Author", info.getAuthor());
		putString(line, "Lyricist", info.getLyricist());
		putString(line, "Copyright1", info.getCopyright1());
		putString(line, "Copyright2", info.getCopyright2());
		putString(line, "Comments", info.getComments());
		if (!line.getFields().isEmpty()) {
			doc.getLines().add(line);
		}
	}

	private static void writePageSetup(final NwctxtDocument doc, final PageSetup setup) {
		if (setup == null) {
			return;
		}
		final NwctxtLine line = new NwctxtLine("PgSetup");
		if (setup.getStaffSize() > 0) {
			line.setScalar("StaffSize", Float.toString(setup.getStaffSize()));
		}
		if (setup.getZoom() != 0) {
			line.setScalar("Zoom", Integer.toString(setup.getZoom()));
		}
		putBool(line, "TitlePage", setup.isTitlePage());
		putBool(line, "JustifyVertically", setup.isJustifyVertically());
		putBool(line, "PrintSystemSepMark", setup.isPrintSystemSeparatorMark());
		putBool(line, "ExtendLastSystem", setup.isExtendLastSystem());
		putBool(line, "DurationPadding", setup.isDurationPadding());
		if (setup.getPageNumbers() != 0) {
			line.setScalar("PageNumbers", Integer.toString(setup.getPageNumbers()));
		}
		if (setup.getStartingBar() != 1) {
			line.setScalar("StartingBar", Integer.toString(setup.getStartingBar()));
		}
		putBool(line, "AllowLayering", setup.isAllowLayering());
		if (!line.getFields().isEmpty()) {
			doc.getLines().add(line);
		}
		final var margins = setup.getMargins();
		final NwctxtLine m = new NwctxtLine("PgMargins");
		if (margins.getLeft() != 0) {
			m.setScalar("Left", Float.toString(margins.getLeft()));
		}
		if (margins.getTop() != 0) {
			m.setScalar("Top", Float.toString(margins.getTop()));
		}
		if (margins.getRight() != 0) {
			m.setScalar("Right", Float.toString(margins.getRight()));
		}
		if (margins.getBottom() != 0) {
			m.setScalar("Bottom", Float.toString(margins.getBottom()));
		}
		putBool(m, "Mirror", margins.isMirror());
		if (!m.getFields().isEmpty()) {
			doc.getLines().add(m);
		}
	}

	private static void writeStaff(final NwctxtDocument doc, final Staff staff) {
		final NwctxtLine add = new NwctxtLine("AddStaff");
		putString(add, "Name", staff.getName());
		putString(add, "Label", staff.getLabel());
		putString(add, "LabelAbbr", staff.getLabelAbbr());
		putString(add, "Group", staff.getGroup());
		doc.getLines().add(add);

		final StaffProperties props = staff.getProperties();
		final NwctxtLine sp = new NwctxtLine("StaffProperties");
		if (props.getEndingBar() != null) {
			sp.setScalar("EndingBar", endingBarLabel(props.getEndingBar()));
		}
		putBool(sp, "Visible", props.isVisible());
		sp.setScalar("BoundaryTop", Integer.toString(props.getBoundaryTop()));
		sp.setScalar("BoundaryBottom", Integer.toString(props.getBoundaryBottom()));
		if (props.isLinesSpecified()) {
			sp.setScalar("Lines", Integer.toString(props.getLines()));
		}
		if (props.getColor() != null) {
			sp.setScalar("Color", props.getColor());
		}
		putBool(sp, "Muted", props.isMuted());
		if (props.getVolume() != 0) {
			sp.setScalar("Volume", Integer.toString(props.getVolume()));
		}
		if (props.getStereoPan() != 0) {
			sp.setScalar("StereoPan", Integer.toString(props.getStereoPan()));
		}
		if (props.getDevice() != 0) {
			sp.setScalar("Device", Integer.toString(props.getDevice()));
		}
		if (props.getChannel() != 0) {
			sp.setScalar("Channel", Integer.toString(props.getChannel()));
		}
		doc.getLines().add(sp);

		final StaffInstrument instrument = staff.getInstrument();
		final NwctxtLine si = new NwctxtLine("StaffInstrument");
		putString(si, "Name", instrument.getName());
		if (instrument.getTransposition() != 0) {
			si.setScalar("Trans", Integer.toString(instrument.getTransposition()));
		}
		final List<String> dyn = new ArrayList<>();
		for (final Dynamics d : Dynamics.values()) {
			dyn.add(Integer.toString(instrument.getDynVel(d)));
		}
		if (!dyn.isEmpty()) {
			si.setScalar("DynVel", String.join(",", dyn));
		}
		doc.getLines().add(si);

		final var lyrics = staff.getLyrics();
		final NwctxtLine ly = new NwctxtLine("Lyrics");
		ly.setScalar("Placement", lyrics.getPlacement() == LyricsPlacement.TOP ? "Top" : "Bottom");
		ly.setScalar("Align", lyrics.getAlignment() == LyricsAlignment.START ? "Start of Accidental/Note"
				: "Standard Rules");
		ly.setScalar("Offset", Integer.toString(lyrics.getOffset()));
		doc.getLines().add(ly);
		for (int line = 0; line < lyrics.getLyricsCount(); line++) {
			final String text = lyrics.getLyrics(line);
			if (text != null && !text.isEmpty()) {
				final NwctxtLine lyric = new NwctxtLine("Lyric" + (line + 1));
				lyric.setString("Text", text);
				doc.getLines().add(lyric);
			}
		}

		for (int i = 0; i < staff.getElementsCount(); i++) {
			final VisibleElement element = staff.getElement(i);
			final NwctxtLine line = writeElement(element);
			if (line != null) {
				doc.getLines().add(line);
			}
		}
	}

	private static NwctxtLine writeElement(final VisibleElement element) {
		if (element instanceof final UserObject user) {
			final NwctxtLine line = new NwctxtLine("User", user.getObjectType());
			if (user.getObjectClass() != UserObjectClass.STANDARD) {
				line.setScalar("Class", user.getObjectClass().getLabel());
			}
			line.setScalar("Pos", positionText(user.getPosition(0)));
			addVisibility(line, user, false);
			for (final Map.Entry<String, String> e : user.getProperties().entrySet()) {
				if ("Class".equals(e.getKey()) || "Pos".equals(e.getKey()) || "Visibility".equals(e.getKey())
						|| "Color".equals(e.getKey()) || "Wide".equals(e.getKey())) {
					continue;
				}
				try {
					line.setValue(e.getKey(), NwctxtValue.parse(e.getValue()));
				} catch (final RuntimeException ex) {
					line.setString(e.getKey(), e.getValue());
				}
			}
			return line;
		}
		if (element instanceof final Clef clef) {
			final NwctxtLine line = new NwctxtLine("Clef");
			line.setScalar("Type", clefType(clef.getType()));
			if (clef.getOctaveShift() != ClefOctaveShift.NONE) {
				line.setScalar("OctaveShift", clefOctave(clef.getOctaveShift()));
			}
			addVisibility(line, clef, true);
			return line;
		}
		if (element instanceof final TimeSignature ts) {
			final NwctxtLine line = new NwctxtLine("TimeSig");
			line.setScalar("Signature", timeSig(ts));
			addVisibility(line, ts, true);
			return line;
		}
		if (element instanceof final KeySignature key) {
			final NwctxtLine line = new NwctxtLine("Key");
			line.setScalar("Signature", keySignature(key));
			addVisibility(line, key, true);
			return line;
		}
		if (element instanceof final Bar bar) {
			final NwctxtLine line = new NwctxtLine("Bar");
			if (bar.getStyle() != null && bar.getStyle() != BarStyle.SINGLE) {
				line.setScalar("Style", barStyle(bar.getStyle()));
			}
			putBool(line, "SysBreak", bar.isSysBreak());
			putBool(line, "XBarCnt", bar.isExcludeFromBarCount());
			addVisibility(line, bar, false);
			return line;
		}
		if (element instanceof final MultiRestBar bar) {
			final NwctxtLine line = new NwctxtLine("RestMultiBar");
			line.setScalar("NumBars", Integer.toString(bar.getBarCount()));
			putBool(line, "PrintOnce", bar.isPrintOnce());
			addVisibility(line, bar, true);
			return line;
		}
		if (element instanceof final Note note) {
			return writeNote("Note", note);
		}
		if (element instanceof final Chord chord) {
			return writeNote("Chord", chord);
		}
		if (element instanceof final Rest rest) {
			final NwctxtLine line = new NwctxtLine("Rest");
			line.setScalar("Dur", durationText(rest.getDuration(), null));
			addVisibility(line, rest, false);
			return line;
		}
		if (element instanceof final RestChord restChord) {
			return writeNote("RestChord", restChord.getChord());
		}
		if (element instanceof final Text text) {
			final NwctxtLine line = new NwctxtLine("Text");
			line.setString("Text", text.getText());
			if (text.getFont() != null) {
				line.setScalar("Font", text.getFont());
			}
			if (text.getScale() != 100f) {
				line.setScalar("Scale", Float.toString(text.getScale()));
			}
			if (text.getJustify() != TextJustify.LEFT) {
				line.setScalar("Justify", text.getJustify() == TextJustify.CENTER ? "Center" : "Right");
			}
			if (text.getPlacement() != TextPlacement.BEST_FIT_FORWARD) {
				line.setScalar("Placement", text.getPlacement().getNwcValue());
			}
			addVisibility(line, text, true);
			return line;
		}
		if (element instanceof final Tempo tempo) {
			final NwctxtLine line = new NwctxtLine("Tempo");
			if (tempo.getTempo() != 0) {
				line.setScalar("Tempo", Integer.toString(tempo.getTempo()));
			}
			if (tempo.getBase() != null) {
				line.setScalar("Base", durationText(tempo.getBase(), null));
			}
			putString(line, "Text", tempo.getText());
			addVisibility(line, tempo, true);
			return line;
		}
		if (element instanceof final InstrumentChange instrument) {
			final NwctxtLine line = new NwctxtLine("Instrument");
			final StaffInstrument si = instrument.getInstrument();
			if (si.getTransposition() != 0) {
				line.setScalar("Trans", Integer.toString(si.getTransposition()));
			}
			addVisibility(line, instrument, true);
			return line;
		}
		if (element instanceof final SustainPedal pedal) {
			final NwctxtLine line = new NwctxtLine("SustainPedal");
			line.setScalar("Status", pedal.getStatus() == SustainPedal.Status.Down ? "Down" : "Released");
			addVisibility(line, pedal, true);
			return line;
		}
		if (element instanceof final Boundary boundary) {
			final NwctxtLine line = new NwctxtLine("Boundary");
			line.setScalar("Style", boundaryStyle(boundary.getStyle()));
			if (boundary.getWidth() != 0) {
				line.setScalar("Width", Integer.toString(boundary.getWidth()));
			}
			putBool(line, "NewPage", boundary.isNewPage());
			putBool(line, "SystemConnections", boundary.isSystemConnections());
			if (boundary.getUpper() != 0) {
				line.setScalar("Upper", Integer.toString(boundary.getUpper()));
			}
			if (boundary.getLower() != 0) {
				line.setScalar("Lower", Integer.toString(boundary.getLower()));
			}
			addVisibility(line, boundary, false);
			return line;
		}
		return null;
	}

	private static NwctxtLine writeNote(final String type, final SoundingElement sounding) {
		final NwctxtLine line = new NwctxtLine(type);
		final Duration dur = sounding.getDuration();
		if (dur != null) {
			line.setScalar("Dur", durationText(dur, sounding));
		}
		if (sounding instanceof final Chord chord && chord.getDuration2() != null) {
			line.setScalar("Dur2", durationText(chord.getDuration2(), sounding));
		}
		final List<String> pos = positions(sounding, false);
		if (!pos.isEmpty()) {
			line.setScalar("Pos", String.join(",", pos));
		}
		if (sounding instanceof final Chord chord) {
			final List<String> pos2 = new ArrayList<>();
			for (int i = 0; i < chord.getPosition2Count(); i++) {
				pos2.add(notePositionText(chord.getPosition2(i), chord.getAccidental2(i),
						chord.isTie2Effective(i), chord.isCourtesyAccidental2(i)));
			}
			if (!pos2.isEmpty()) {
				line.setScalar("Pos2", String.join(",", pos2));
			}
		}
		final List<String> opts = new ArrayList<>();
		if (sounding.isSlur()) {
			opts.add("Slur=" + (sounding.getSlurDirection() == SlurDirection.DOWNWARD ? "Downward" : "Upward"));
		}
		if (sounding.getBeamPosition() != null) {
			opts.add("Beam=" + beamPosition(sounding.getBeamPosition()));
		}
		if (sounding.getStemDirection() != StemDirection.AUTO) {
			opts.add("Stem=" + (sounding.getStemDirection() == StemDirection.DOWN ? "Down" : "Up"));
		}
		if (sounding.getStemLength() != null) {
			opts.add("StemLength=" + sounding.getStemLength());
		}
		if (sounding.isMuted()) {
			opts.add("Muted");
		}
		if (sounding.getNoteheadShape() != NoteheadShape.STANDARD) {
			opts.add("Notehead=" + sounding.getNoteheadShape().name());
		}
		if (sounding.isGrace()) {
			// grace is represented by the Grace articulation in Dur
			opts.removeIf(s -> s.startsWith("Grace"));
		}
		if (!opts.isEmpty()) {
			line.setScalar("Opts", String.join(",", opts));
		}
		addVisibility(line, sounding, false);
		return line;
	}

	private static List<String> positions(final SoundingElement sounding, final boolean pos2) {
		final List<String> result = new ArrayList<>();
		if (sounding instanceof final Chord chord && pos2) {
			for (int i = 0; i < chord.getPosition2Count(); i++) {
				result.add(notePositionText(chord.getPosition2(i), chord.getAccidental2(i),
						chord.isTie2Effective(i), chord.isCourtesyAccidental2(i)));
			}
		} else {
			for (int i = 0; i < sounding.getPositionCount(); i++) {
				result.add(notePositionText(sounding.getPosition(i), sounding.getAccidental(i),
						sounding.isTieEffective(i), sounding.isCourtesyAccidental(i)));
			}
		}
		return result;
	}

	private static String notePositionText(final float position, final Accidental accidental, final boolean tie,
			final boolean courtesy) {
		final StringBuilder sb = new StringBuilder();
		if (accidental != null) {
			sb.append(accidentalChar(accidental));
		}
		sb.append(positionText(position));
		if (tie) {
			sb.append('^');
		}
		if (courtesy) {
			sb.append(')');
		}
		return sb.toString();
	}

	private static String durationText(final Duration duration, final SoundingElement sounding) {
		if (duration == null) {
			return "Whole";
		}
		final List<String> parts = new ArrayList<>();
		parts.add(durationBase(duration.getDuration()));
		if (duration.getDotted() == 1) {
			parts.add("Dotted");
		} else if (duration.getDotted() >= 2) {
			parts.add("DblDotted");
		}
		if (sounding != null) {
			if (sounding.isGrace()) {
				parts.add("Grace");
			}
			parts.addAll(articulations(sounding));
		}
		if (duration.getTupletDivisor() > 1) {
			if (duration.getTupletDivisor() == 3 && duration.getTupletTime() == 2
					&& (duration.getTupletPosition() == null
							|| duration.getTupletPosition() == TupletPosition.MIDDLE)) {
				parts.add("Triplet");
			} else {
				final String pos = duration.getTupletPosition() == null ? "Middle"
						: duration.getTupletPosition().name();
				parts.add("Triplet=" + pos);
			}
		}
		return String.join(",", parts);
	}

	private static List<String> articulations(final SoundingElement sounding) {
		final List<String> result = new ArrayList<>();
		for (final Articulation art : sounding.getArticulations()) {
			if (art == Articulation.GRACE) {
				continue;
			}
			final String value = switch (art) {
			case ACCENT -> "Accent";
			case STACCATO -> "Staccato";
			case TENUTO -> "Tenuto";
			case STACCATISSIMO -> "Staccatissimo";
			case SLUR -> "Slur";
			case MARCATO -> "Marcato";
			default -> null;
			};
			if (value != null) {
				result.add(value);
			}
		}
		return result;
	}

	private static String durationBase(final NoteDuration duration) {
		return switch (duration) {
		case WHOLE -> "Whole";
		case HALF -> "Half";
		case QUARTER -> "4th";
		case EIGHTH -> "8th";
		case SIXTEENTH -> "16th";
		case THIRTY_SECOND -> "32nd";
		case SIXTY_FOURTH -> "64th";
		};
	}

	private static void addVisibility(final NwctxtLine line, final VisibleElement element, final boolean position) {
		final Visibility visibility = element.getVisibility();
		if (visibility != null && visibility != Visibility.DEFAULT) {
			line.setScalar("Visibility", visibilityLabel(visibility));
		}
		if (element.isWide()) {
			line.setScalar("Wide", "Y");
		}
		if (element.getColor() != null) {
			line.setScalar("Color", element.getColor());
		}
		if (position && element.getPositionCount() > 0) {
			if (line.getValue("Pos") == null) {
				line.setScalar("Pos", positionText(element.getPosition(0)));
			}
		}
	}

	private static void putString(final NwctxtLine line, final String key, final String value) {
		if (value != null) {
			line.setString(key, value);
		}
	}

	private static void setScalar(final NwctxtLine line, final String key, final String value) {
		line.setValue(key, NwctxtValue.ofScalar(value));
	}

	private static void putBool(final NwctxtLine line, final String key, final boolean value) {
		if (value) {
			setScalar(line, key, "Y");
		}
	}

	private static String positionText(final float position) {
		if (position == (int) position) {
			return Integer.toString((int) position);
		}
		return Float.toString(position);
	}

	private static String accidentalChar(final Accidental accidental) {
		return switch (accidental) {
		case NATURAL -> "n";
		case SHARP -> "#";
		case FLAT -> "b";
		case DOUBLE_SHARP -> "x";
		case DOUBLE_FLAT -> "v";
		};
	}

	private static String visibilityLabel(final Visibility visibility) {
		return switch (visibility) {
		case DEFAULT -> "Default";
		case ALWAYS -> "Always";
		case TOP_STAFF -> "Top Staff Only";
		case SINGLE_STAFF_PRINTS -> "Single Staff Prints";
		case MULTI_STAFF_PRINTS -> "Multi Staff Prints";
		case NEVER -> "Never";
		};
	}

	private static String barStyle(final BarStyle style) {
		return switch (style) {
		case SINGLE -> "Single";
		case DOUBLE -> "Double";
		case BROKEN_SINGLE -> "BrokenSingle";
		case BROKEN_DOUBLE -> "BrokenDouble";
		case SECTION_OPEN -> "SectionOpen";
		case SECTION_CLOSE -> "SectionClose";
		case LOCAL_REPEAT_OPEN -> "LocalRepeatOpen";
		case LOCAL_REPEAT_CLOSE -> "LocalRepeatClose";
		case MASTER_REPEAT_OPEN -> "MasterRepeatOpen";
		case MASTER_REPEAT_CLOSE -> "MasterRepeatClose";
		case TRANSPARENT -> "Transparent";
		};
	}

	private static String endingBarLabel(final EndingBar endingBar) {
		return switch (endingBar) {
		case NONE -> "Open (hidden)";
		case SECTION_CLOSE -> "Section Close";
		case MASTER_REPEAST_CLOSE -> "Master Repeat Close";
		case SINGLE -> "Single";
		case DOUBLE -> "Double";
		};
	}

	private static String boundaryStyle(final BoundaryStyle style) {
		return switch (style) {
		case COLLAPSE -> "Collapse";
		case END_COLLAPSE -> "EndCollapse";
		case GAP -> "Gap";
		case NEW_SYSTEM -> "NewSystem";
		case NEW_SIZE -> "NewSize";
		case RESET -> "Reset";
		};
	}

	private static String clefType(final ClefType type) {
		return switch (type) {
		case TREBLE -> "Treble";
		case BASS -> "Bass";
		case ALTO -> "Alto";
		case TENOR -> "Tenor";
		case PERCUSSION -> "Percussion";
		};
	}

	private static String clefOctave(final ClefOctaveShift shift) {
		return switch (shift) {
		case NONE -> "None";
		case OCTAVE_UP -> "Octave Up";
		case OCTAVE_DOWN -> "Octave Down";
		};
	}

	private static String timeSig(final TimeSignature ts) {
		if (ts.getSig() == TimeSig.COMMON_TIME) {
			return "Common";
		}
		if (ts.getSig() == TimeSig.ALLA_BREVE) {
			return "AllaBreve";
		}
		final int den = switch (ts.getBeatValue()) {
		case WHOLE -> 1;
		case HALF -> 2;
		case QUARTER -> 4;
		case EIGHTH -> 8;
		case SIXTEENTH -> 16;
		case THIRTY_SECOND -> 32;
		default -> 4;
		};
		return ts.getBeats() + "/" + den;
	}

	private static String keySignature(final KeySignature key) {
		final List<String> result = new ArrayList<>();
		for (final char c : new char[] { 'F', 'C', 'G', 'D', 'A', 'E', 'B' }) {
			final Accidental acc = key.get(c);
			if (acc != null && acc != Accidental.NATURAL) {
				result.add(c + accidentalChar(acc));
			}
		}
		if (result.isEmpty()) {
			final Tonic tonic = key.getTonic();
			return tonic == null ? "C" : tonic.name();
		}
		return String.join(",", result);
	}

	private static String beamPosition(final BeamPosition beam) {
		return switch (beam) {
		case FIRST -> "First";
		case MIDDLE -> "Middle";
		case END -> "End";
		};
	}
}
