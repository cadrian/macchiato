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
package net.cadrian.macchiatogui.nwc.mgz;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.Assert;
import org.junit.Test;

import com.google.gson.Gson;

import net.cadrian.macchiatogui.nwc.mgz.dto.MgzCaret;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzFile;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzSelection;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzUiState;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Articulation;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.BarNumbers;
import net.cadrian.macchiatogui.nwc.model.BarStyle;
import net.cadrian.macchiatogui.nwc.model.BeamPosition;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.ClefOctaveShift;
import net.cadrian.macchiatogui.nwc.model.ClefType;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Dynamic;
import net.cadrian.macchiatogui.nwc.model.DynamicStyle;
import net.cadrian.macchiatogui.nwc.model.DynamicVariance;
import net.cadrian.macchiatogui.nwc.model.DynamicVarianceStyle;
import net.cadrian.macchiatogui.nwc.model.DynamicStyle;
import net.cadrian.macchiatogui.nwc.model.Dynamics;
import net.cadrian.macchiatogui.nwc.model.Editor;
import net.cadrian.macchiatogui.nwc.model.EndingBar;
import net.cadrian.macchiatogui.nwc.model.Font;
import net.cadrian.macchiatogui.nwc.model.HairPin;
import net.cadrian.macchiatogui.nwc.model.KeySignature;
import net.cadrian.macchiatogui.nwc.model.Lyrics;
import net.cadrian.macchiatogui.nwc.model.LyricsAlignment;
import net.cadrian.macchiatogui.nwc.model.LyricsPlacement;
import net.cadrian.macchiatogui.nwc.model.MultiRestBar;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.NoteheadShape;
import net.cadrian.macchiatogui.nwc.model.PageSetup;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.SlurDirection;
import net.cadrian.macchiatogui.nwc.model.SongInfo;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.StaffInstrument;
import net.cadrian.macchiatogui.nwc.model.StaffLabels;
import net.cadrian.macchiatogui.nwc.model.StaffProperties;
import net.cadrian.macchiatogui.nwc.model.StemDirection;
import net.cadrian.macchiatogui.nwc.model.SustainPedal;
import net.cadrian.macchiatogui.nwc.model.Tempo;
import net.cadrian.macchiatogui.nwc.model.TieDirection;
import net.cadrian.macchiatogui.nwc.model.TimeSig;
import net.cadrian.macchiatogui.nwc.model.TimeSignature;
import net.cadrian.macchiatogui.nwc.model.Tonic;
import net.cadrian.macchiatogui.nwc.model.TupletPosition;
import net.cadrian.macchiatogui.nwc.model.Visibility;
import net.cadrian.macchiatogui.nwc.model.WithNextStaff;

public class TestMgzScore {

	private static final Gson GSON = new Gson();

	@Test
	public void fullRoundTrip() throws Exception {
		final Score score = sampleScore();
		final MgzUiState uiState = new MgzUiState(true, new MgzCaret(0, 42.5, 3, null),
				List.of(new MgzSelection(0, 1, 3)));

		final Path path = Files.createTempFile("macchiato", ".mgz");
		try {
			new MgzScoreWriter().write(score, uiState, path);
			final MgzScoreReader.Result read = new MgzScoreReader().read(path);

			Assert.assertEquals(GSON.toJson(MgzScoreCodec.toFile(score, uiState)),
					GSON.toJson(MgzScoreCodec.toFile(read.score(), read.uiState())));

			final Staff readStaff = read.score().getStaff(0);
			Assert.assertEquals("Soprano", readStaff.getName());
			Assert.assertEquals("S", readStaff.getLabel());
			Assert.assertEquals("S", readStaff.getLabelAbbr());
			Assert.assertEquals("Voices", readStaff.getGroup());

			final Bar readBar = (Bar) readStaff.getElement(6);
			Assert.assertEquals(BarStyle.DOUBLE, readBar.getStyle());
			Assert.assertTrue(readBar.isSysBreak());
			Assert.assertTrue(readBar.isExcludeFromBarCount());

			final StaffProperties readProperties = readStaff.getProperties();
			Assert.assertEquals(EndingBar.MASTER_REPEAST_CLOSE, readProperties.getEndingBar());
			Assert.assertTrue(readProperties.isVisible());
			Assert.assertEquals(4, readProperties.getBoundaryTop());
			Assert.assertEquals(5, readProperties.getBoundaryBottom());
			Assert.assertEquals(5, readProperties.getLines());
			final WithNextStaff readWithNext = readProperties.getWithNextStaff();
			Assert.assertTrue(readWithNext.isBracket());
			Assert.assertTrue(readWithNext.isBrace());
			Assert.assertTrue(readWithNext.isConnectBars());
			Assert.assertTrue(readWithNext.isLayer());
			Assert.assertEquals("Black", readProperties.getColor());
			Assert.assertTrue(readProperties.isMuted());
			Assert.assertEquals(100, readProperties.getVolume());
			Assert.assertEquals(50, readProperties.getStereoPan());
			Assert.assertEquals(1, readProperties.getDevice());
			Assert.assertEquals(2, readProperties.getChannel());
			Assert.assertTrue(readProperties.isLayeredLowerVoiceDotPlacement());

			final StaffInstrument readInstrument = readStaff.getInstrument();
			Assert.assertEquals("Piano", readInstrument.getName());
			Assert.assertTrue(readInstrument.isSendPatch());
			Assert.assertEquals(1, readInstrument.getPatch());
			Assert.assertTrue(readInstrument.isSendBankSelect());
			Assert.assertEquals(2, readInstrument.getBankMSB());
			Assert.assertEquals(3, readInstrument.getBankLSB());
			Assert.assertEquals(4, readInstrument.getTransposition());
			Assert.assertTrue(readInstrument.isPitchBendRangeEnabled());
			Assert.assertEquals(12, readInstrument.getPitchBendRange());
			for (final Dynamics dynamics : Dynamics.values()) {
				Assert.assertEquals(dynamics.name(), readInstrument.getDynVel(dynamics),
						score.getStaff(0).getInstrument().getDynVel(dynamics));
			}
		} finally {
			Files.deleteIfExists(path);
		}
	}

	@Test
	public void missingEntryIsRejected() throws Exception {
		final Path path = Files.createTempFile("macchiato", ".mgz");
		try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(path))) {
			zip.putNextEntry(new ZipEntry("other.json"));
			zip.write("{}".getBytes(StandardCharsets.UTF_8));
			zip.closeEntry();
		}
		try {
			new MgzScoreReader().read(path);
			Assert.fail("expected MgzFormatException");
		} catch (final MgzFormatException e) {
			Assert.assertTrue(e.getMessage().contains("missing entry"));
		} finally {
			Files.deleteIfExists(path);
		}
	}

	@Test
	public void newerVersionIsRejected() throws Exception {
		final Score score = sampleScore();
		final MgzUiState uiState = new MgzUiState(false, new MgzCaret(0, 0.0, 0, null), List.of());
		final MgzFile file = MgzScoreCodec.toFile(score, uiState);
		final MgzFile newer = new MgzFile(file.format(), file.formatVersion() + 1, file.uiState(), file.score());

		final Path path = Files.createTempFile("macchiato", ".mgz");
		try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(path))) {
			zip.putNextEntry(new ZipEntry(MgzScoreWriter.ENTRY_NAME));
			zip.write(GSON.toJson(newer).getBytes(StandardCharsets.UTF_8));
			zip.closeEntry();
		}
		try {
			new MgzScoreReader().read(path);
			Assert.fail("expected MgzFormatException");
		} catch (final MgzFormatException e) {
			Assert.assertTrue(e.getMessage().contains("unsupported formatVersion"));
		} finally {
			Files.deleteIfExists(path);
		}
	}

	@Test
	public void unknownElementTypeIsRejected() {
		final com.google.gson.JsonObject obj = com.google.gson.JsonParser.parseString("{\"type\":\"future\"}")
				.getAsJsonObject();
		try {
			MgzElementCodec.fromJson(obj);
			Assert.fail("expected MgzFormatException");
		} catch (final MgzFormatException e) {
			Assert.assertTrue(e.getMessage().contains("unknown element type future"));
		}
	}

	@Test
	public void noteAttributesRoundTrip() throws Exception {
		final Score score = new Score("ignored");
		final Staff staff = new Staff();
		staff.setName("S");
		final Note note = new Note();
		final Duration duration = new Duration();
		duration.setDuration(NoteDuration.QUARTER);
		duration.setDotted(2);
		note.setDuration(duration);
		note.addArticulation(Articulation.STACCATO);
		note.addArticulation(Articulation.TENUTO);
		note.addArticulation(Articulation.ACCENT);
		note.addArticulation(Articulation.GRACE);
		note.setPosition(0, 3.0f);
		staff.addElement(note);
		score.addStaff(staff);
		final Path path = Files.createTempFile("macchiato-attrs", ".mgz");
		try {
			new MgzScoreWriter().write(score, new MgzUiState(false, new MgzCaret(0, 0.0, 0, null), List.of()), path);
			final Score read = new MgzScoreReader().read(path).score();
			final Note readNote = (Note) read.getStaff(0).getElement(0);
			Assert.assertEquals(2, readNote.getDuration().getDotted());
			Assert.assertTrue(readNote.isArticulation(Articulation.STACCATO));
			Assert.assertTrue(readNote.isArticulation(Articulation.TENUTO));
			Assert.assertTrue(readNote.isArticulation(Articulation.ACCENT));
			Assert.assertTrue(readNote.isArticulation(Articulation.GRACE));
			Assert.assertTrue(readNote.isGrace());
		} finally {
			Files.deleteIfExists(path);
		}
	}

	@Test
	public void dynamicAttributesRoundTrip() throws Exception {
		final Score score = new Score("ignored");
		final Staff staff = new Staff();
		staff.setName("S");
		final Dynamic dynamic = new Dynamic();
		dynamic.setStyle(DynamicStyle.pp);
		dynamic.setVelocityOverride(55);
		dynamic.setVolumeOverride(80);
		dynamic.setPosition(0, 3f);
		staff.addElement(dynamic);
		final DynamicVariance variance = new DynamicVariance();
		variance.setStyle(DynamicVarianceStyle.DIMINUENDO);
		variance.setPosition(0, -2f);
		variance.setVisibility(Visibility.NEVER);
		staff.addElement(variance);
		final Note note = new Note();
		final Duration duration = new Duration();
		duration.setDuration(NoteDuration.QUARTER);
		note.setDuration(duration);
		note.setPosition(0, 1f);
		note.setHairPin(HairPin.CRESCENDO);
		staff.addElement(note);
		score.addStaff(staff);
		final Path path = Files.createTempFile("macchiato-dynamics", ".mgz");
		try {
			new MgzScoreWriter().write(score, new MgzUiState(false, new MgzCaret(0, 0.0, 0, null), List.of()), path);
			final Score read = new MgzScoreReader().read(path).score();
			final Staff rs = read.getStaff(0);
			final Dynamic rd = (Dynamic) rs.getElement(0);
			Assert.assertTrue(rd.isVelocityOverridden());
			Assert.assertEquals(55, rd.getVelocityOverride().intValue());
			Assert.assertTrue(rd.isVolumeOverridden());
			Assert.assertEquals(80, rd.getVolumeOverride().intValue());
			final DynamicVariance rv = (DynamicVariance) rs.getElement(1);
			Assert.assertEquals(DynamicVarianceStyle.DIMINUENDO, rv.getStyle());
			Assert.assertEquals(-2f, rv.getPosition(0), 0f);
			Assert.assertEquals(Visibility.NEVER, rv.getVisibility());
			Assert.assertEquals(HairPin.CRESCENDO, ((Note) rs.getElement(2)).getHairPin());
		} finally {
			Files.deleteIfExists(path);
		}
	}

	@Test
	public void tupletExplicitTimeAndLegacyFallback() throws Exception {
		final Duration triplet = new Duration();
		triplet.setDuration(NoteDuration.QUARTER);
		triplet.setTupletDivisor(3);
		triplet.setTupletTime(2);
		triplet.setTupletPosition(TupletPosition.MIDDLE);
		final Duration duplet = new Duration();
		duplet.setDuration(NoteDuration.QUARTER);
		duplet.setTupletDivisor(2);
		duplet.setTupletTime(3);
		duplet.setTupletPosition(TupletPosition.FIRST);

		final com.google.gson.JsonElement encoded = MgzElementCodec.duration(duplet);
		Assert.assertEquals(3, encoded.getAsJsonObject().get("tupletTime").getAsInt());
		final Duration decoded = MgzElementCodec.duration(encoded);
		Assert.assertEquals(2, decoded.getTupletDivisor());
		Assert.assertEquals(3, decoded.getTupletTime());
		Assert.assertEquals(TupletPosition.FIRST, decoded.getTupletPosition());

		// Legacy JSON without tupletTime falls back to the divisor-only heuristic.
		final com.google.gson.JsonObject legacyJson = com.google.gson.JsonParser.parseString(
				"{\"duration\":\"QUARTER\",\"tupletDivisor\":3,\"tupletPosition\":\"MIDDLE\"}")
				.getAsJsonObject();
		final Duration legacy = MgzElementCodec.duration(legacyJson);
		Assert.assertEquals(3, legacy.getTupletDivisor());
		Assert.assertEquals(2, legacy.getTupletTime());
		Assert.assertEquals(TupletPosition.MIDDLE, legacy.getTupletPosition());

		// Full score round-trip preserves both ratios and positions.
		final Score score = new Score("ignored");
		final Staff staff = new Staff();
		staff.setName("S");
		final Note tripletNote = new Note();
		tripletNote.setDuration(triplet);
		tripletNote.setPosition(0, 0f);
		staff.addElement(tripletNote);
		final Note dupletNote = new Note();
		dupletNote.setDuration(duplet);
		dupletNote.setPosition(0, 1f);
		staff.addElement(dupletNote);
		score.addStaff(staff);
		final Path path = Files.createTempFile("macchiato-tuplets", ".mgz");
		try {
			new MgzScoreWriter().write(score, new MgzUiState(false, new MgzCaret(0, 0.0, 0, null), List.of()), path);
			final Score read = new MgzScoreReader().read(path).score();
			final Note readTriplet = (Note) read.getStaff(0).getElement(0);
			final Note readDuplet = (Note) read.getStaff(0).getElement(1);
			Assert.assertEquals(3, readTriplet.getDuration().getTupletDivisor());
			Assert.assertEquals(2, readTriplet.getDuration().getTupletTime());
			Assert.assertEquals(TupletPosition.MIDDLE, readTriplet.getDuration().getTupletPosition());
			Assert.assertEquals(2, readDuplet.getDuration().getTupletDivisor());
			Assert.assertEquals(3, readDuplet.getDuration().getTupletTime());
			Assert.assertEquals(TupletPosition.FIRST, readDuplet.getDuration().getTupletPosition());
		} finally {
			Files.deleteIfExists(path);
		}
	}

	private static Score sampleScore() {
		final Score score = new Score("ignored");
		final Editor editor = score.getProperties().getEditor();
		editor.setActiveStaff(0);
		editor.setCaretIndex(2);
		editor.setCaretPos(4);

		final SongInfo songInfo = score.getProperties().getSongInfo();
		songInfo.setTitle("Title");
		songInfo.setAuthor("Author");
		songInfo.setLyricist("Lyricist");
		songInfo.setCopyright1("C1");
		songInfo.setCopyright2("C2");
		songInfo.setComments("Comments");

		final PageSetup pageSetup = score.getProperties().getPageSetup();
		pageSetup.setStaffSize(1.5f);
		pageSetup.setZoom(110);
		pageSetup.setTitlePage(true);
		pageSetup.setJustifyVertically(true);
		pageSetup.setPrintSystemSeparatorMark(true);
		pageSetup.setExtendLastSystem(true);
		pageSetup.setDurationPadding(true);
		pageSetup.setPageNumbers(2);
		pageSetup.setStaffLabels(StaffLabels.FIRST_SYSTEM);
		pageSetup.setBarNumbers(BarNumbers.BOXED);
		pageSetup.setStartingBar(5);
		pageSetup.getMargins().setLeft(1);
		pageSetup.getMargins().setTop(2);
		pageSetup.getMargins().setRight(3);
		pageSetup.getMargins().setBottom(4);
		pageSetup.getMargins().setMirror(true);
		final Font font = pageSetup.getFonts().getFont("Staff");
		font.setTypeface("Arial");
		font.setSize(8.5f);
		font.setBold(true);
		font.setItalic(true);
		font.setCharSet(1);

		final Staff staff = new Staff();
		staff.setName("Soprano");
		staff.setLabel("S");
		staff.setLabelAbbr("S");
		staff.setGroup("Voices");

		final StaffInstrument instrument = staff.getInstrument();
		instrument.setName("Piano");
		instrument.setSendPatch(true);
		instrument.setPatch(1);
		instrument.setSendBankSelect(true);
		instrument.setBankMSB(2);
		instrument.setBankLSB(3);
		instrument.setTransposition(4);
		instrument.setPitchBendRangeEnabled(true);
		instrument.setPitchBendRange(12);
		instrument.setDynVel(Dynamics.FORTE, 100);

		final Lyrics lyrics = staff.getLyrics();
		lyrics.setPlacement(LyricsPlacement.TOP);
		lyrics.setAlignment(LyricsAlignment.START);
		lyrics.setOffset(1);
		lyrics.setLyrics(0, "la");
		lyrics.setLyrics(1, "la");

		final StaffProperties properties = staff.getProperties();
		properties.setEndingBar(EndingBar.MASTER_REPEAST_CLOSE);
		properties.setVisible(true);
		properties.setBoundaryTop(4);
		properties.setBoundaryBottom(5);
		properties.setLines(5);
		final WithNextStaff withNext = properties.getWithNextStaff();
		withNext.setBracket(true);
		withNext.setBrace(true);
		withNext.setConnectBars(true);
		withNext.setLayer(true);
		properties.setColor("Black");
		properties.setMuted(true);
		properties.setVolume(100);
		properties.setStereoPan(50);
		properties.setDevice(1);
		properties.setChannel(2);
		properties.setLayeredLowerVoiceDotPlacement(true);

		final Clef clef = new Clef();
		clef.setVisibility(Visibility.TOP_STAFF);
		clef.setType(ClefType.TENOR);
		clef.setOctaveShift(ClefOctaveShift.OCTAVE_DOWN);
		staff.addElement(clef);

		final KeySignature keySignature = new KeySignature();
		keySignature.setTonic(Tonic.G);
		keySignature.setB(Accidental.FLAT);
		keySignature.setE(Accidental.FLAT);
		keySignature.setA(Accidental.NATURAL);
		keySignature.setD(Accidental.SHARP);
		keySignature.setG(Accidental.NATURAL);
		keySignature.setC(Accidental.NATURAL);
		keySignature.setF(Accidental.SHARP);
		staff.addElement(keySignature);

		final TimeSignature timeSignature = new TimeSignature();
		timeSignature.setSig(TimeSig.COMMON_TIME);
		timeSignature.setBeats(3);
		timeSignature.setBeatValue(NoteDuration.EIGHTH);
		staff.addElement(timeSignature);

		final Note note = new Note();
		note.setVisibility(Visibility.ALWAYS);
		note.setWide(true);
		note.setColor("Black");
		note.setPosition(0, 0);
		note.setDuration(duration(NoteDuration.QUARTER, 1));
		note.addArticulation(Articulation.ACCENT);
		note.setTie(0, true);
		note.setAccidental(0, Accidental.SHARP);
		note.setNoteheadShape(NoteheadShape.DIAMOND);
		note.setCourtesyAccidental(0, true);
		note.setStemDirection(StemDirection.DOWN);
		note.setBeamPosition(BeamPosition.END);
		note.setStemLength(4f);
		note.setSlurDirection(SlurDirection.UPWARD);
		note.setTieDirection(TieDirection.DOWNWARD);
		note.setSlur(true);
		note.setTie(true);
		note.setExtraNoteSpace(2.0f);
		note.setMuted(true);
		staff.addElement(note);

		final Chord chord = new Chord();
		chord.setPosition(0, 0);
		chord.setPosition(1, 2);
		chord.setPosition(2, 4);
		chord.setDuration(duration(NoteDuration.HALF, 0));
		chord.setTie(0, true);
		chord.setAccidental(0, Accidental.NATURAL);
		chord.setTie(1, false);
		chord.setAccidental(1, Accidental.SHARP);
		chord.setTie(2, true);
		chord.setAccidental(2, Accidental.DOUBLE_FLAT);
		chord.setDuration2(duration(NoteDuration.HALF, 0));
		chord.setPosition2(0, 0);
		chord.setPosition2(1, 2);
		chord.setPosition2(2, 4);
		chord.setTie2(0, true);
		chord.setTie2(1, false);
		chord.setTie2(2, true);
		chord.setAccidental2(0, Accidental.NATURAL);
		chord.setAccidental2(1, Accidental.DOUBLE_SHARP);
		chord.setAccidental2(2, Accidental.FLAT);
		staff.addElement(chord);

		final Rest rest = new Rest();
		rest.setDuration(duration(NoteDuration.QUARTER, 0));
		staff.addElement(rest);

		final Bar bar = new Bar();
		bar.setStyle(BarStyle.DOUBLE);
		bar.setSysBreak(true);
		bar.setExcludeFromBarCount(true);
		staff.addElement(bar);

		final MultiRestBar multiRestBar = new MultiRestBar();
		multiRestBar.setStyle(BarStyle.SINGLE);
		multiRestBar.setBarCount(4);
		multiRestBar.setPrintOnce(true);
		multiRestBar.setShowBars(false);
		multiRestBar.setShowRests(true);
		staff.addElement(multiRestBar);

		final Dynamic dynamic = new Dynamic();
		dynamic.setStyle(DynamicStyle.mf);
		staff.addElement(dynamic);

		final Tempo tempo = new Tempo();
		tempo.setTempo(120);
		tempo.setBase(duration(NoteDuration.QUARTER, 0));
		tempo.setText("Allegro");
		staff.addElement(tempo);

		final SustainPedal sustainPedal = new SustainPedal();
		sustainPedal.setStatus(SustainPedal.Status.Released);
		staff.addElement(sustainPedal);

		final Bar closingBar = staff.getClosingBar();
		closingBar.setVisibility(Visibility.DEFAULT);
		closingBar.setStyle(BarStyle.SECTION_CLOSE);

		score.addStaff(staff);
		return score;
	}

	private static Duration duration(final NoteDuration noteDuration, final int dotted) {
		final Duration result = new Duration();
		result.setDuration(noteDuration);
		result.setDotted(dotted);
		return result;
	}

}
