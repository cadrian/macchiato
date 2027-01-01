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

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.util.EnumSet;
import java.util.Map;

import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Articulation;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.BarStyle;
import net.cadrian.macchiatogui.nwc.model.Boundary;
import net.cadrian.macchiatogui.nwc.model.BoundaryStyle;
import net.cadrian.macchiatogui.nwc.model.BeamPosition;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.ClefOctaveShift;
import net.cadrian.macchiatogui.nwc.model.ClefType;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Dynamic;
import net.cadrian.macchiatogui.nwc.model.DynamicVariance;
import net.cadrian.macchiatogui.nwc.model.DynamicVarianceStyle;
import net.cadrian.macchiatogui.nwc.model.DynamicStyle;
import net.cadrian.macchiatogui.nwc.model.Dynamics;
import net.cadrian.macchiatogui.nwc.model.Ending;
import net.cadrian.macchiatogui.nwc.model.Flow;
import net.cadrian.macchiatogui.nwc.model.FlowStyle;
import net.cadrian.macchiatogui.nwc.model.HairPin;
import net.cadrian.macchiatogui.nwc.model.InstrumentChange;
import net.cadrian.macchiatogui.nwc.model.KeySignature;
import net.cadrian.macchiatogui.nwc.model.LyricSyllableMode;
import net.cadrian.macchiatogui.nwc.model.Marker;
import net.cadrian.macchiatogui.nwc.model.MarkerTarget;
import net.cadrian.macchiatogui.nwc.model.Mpc;
import net.cadrian.macchiatogui.nwc.model.MpcController;
import net.cadrian.macchiatogui.nwc.model.MpcPoint;
import net.cadrian.macchiatogui.nwc.model.MpcStyle;
import net.cadrian.macchiatogui.nwc.model.MultiRestBar;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.NoteheadShape;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.RestChord;
import net.cadrian.macchiatogui.nwc.model.SlurDirection;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.StaffInstrument;
import net.cadrian.macchiatogui.nwc.model.StemDirection;
import net.cadrian.macchiatogui.nwc.model.SustainPedal;
import net.cadrian.macchiatogui.nwc.model.Tempo;
import net.cadrian.macchiatogui.nwc.model.TempoVariance;
import net.cadrian.macchiatogui.nwc.model.TempoVarianceStyle;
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
import net.cadrian.macchiatogui.nwc.model.VisitableElementVisitor;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

public final class MgzElementCodec {

	private MgzElementCodec() {
	}

	public static JsonObject toJson(final VisibleElement element) {
		final JsonObject result = new JsonObject();
		element.accept(new JsonWriter(result));
		return result;
	}

	private static final class JsonWriter implements VisitableElementVisitor {

		private final JsonObject result;

		JsonWriter(final JsonObject result) {
			this.result = result;
		}

		@Override
		public void visitClef(final Clef clef) {
			result.addProperty("type", "clef");
			writeCommon(result, clef);
			result.addProperty("clefType", clef.getType().name());
			result.addProperty("octaveShift", clef.getOctaveShift().name());
		}

		@Override
		public void visitKeySignature(final KeySignature keySignature) {
			result.addProperty("type", "keySignature");
			writeCommon(result, keySignature);
			result.addProperty("tonic", keySignature.getTonic().name());
			final JsonObject accidentals = new JsonObject();
			accidentals.addProperty("B", keySignature.getB().name());
			accidentals.addProperty("E", keySignature.getE().name());
			accidentals.addProperty("A", keySignature.getA().name());
			accidentals.addProperty("D", keySignature.getD().name());
			accidentals.addProperty("G", keySignature.getG().name());
			accidentals.addProperty("C", keySignature.getC().name());
			accidentals.addProperty("F", keySignature.getF().name());
			result.add("accidentals", accidentals);
		}

		@Override
		public void visitNote(final Note note) {
			result.addProperty("type", "note");
			writeCommon(result, note);
			writeSounding(result, note);
		}

		@Override
		public void visitRest(final Rest rest) {
			result.addProperty("type", "rest");
			writeCommon(result, rest);
			result.add("duration", duration(rest.getDuration()));
			result.addProperty("slurDirection", rest.getSlurDirection().name());
			result.addProperty("lyricNever", rest.isLyricNever());
			result.addProperty("lyricMode", rest.getLyricSyllableMode().name());
			result.addProperty("extraDotSpacing", rest.getExtraDotSpacing());
		}

		@Override
		public void visitBar(final Bar bar) {
			result.addProperty("type", "bar");
			writeCommon(result, bar);
			writeBar(result, bar);
		}

		@Override
		public void visitMultiRestBar(final MultiRestBar multiRestBar) {
			result.addProperty("type", "multiRestBar");
			writeCommon(result, multiRestBar);
			writeBar(result, multiRestBar);
			result.addProperty("barCount", multiRestBar.getBarCount());
			result.addProperty("printOnce", multiRestBar.isPrintOnce());
			result.addProperty("showBars", multiRestBar.isShowBars());
			result.addProperty("showRests", multiRestBar.isShowRests());
		}

		@Override
		public void visitBoundary(final Boundary boundary) {
			result.addProperty("type", "boundary");
			writeCommon(result, boundary);
			result.addProperty("style", boundary.getStyle().name());
			result.addProperty("width", boundary.getWidth());
			result.addProperty("systemConnections", boundary.isSystemConnections());
			result.addProperty("newPage", boundary.isNewPage());
			result.addProperty("upper", boundary.getUpper());
			result.addProperty("lower", boundary.getLower());
		}

		@Override
		public void visitTimeSignature(final TimeSignature timeSignature) {
			result.addProperty("type", "timeSignature");
			writeCommon(result, timeSignature);
			result.addProperty("sig", timeSignature.getSig().name());
			result.addProperty("beats", timeSignature.getBeats());
			result.addProperty("beatValue", timeSignature.getBeatValue().name());
		}

		@Override
		public void visitChord(final Chord chord) {
			result.addProperty("type", "chord");
			writeCommon(result, chord);
			writeSounding(result, chord);
			writeSecondVoice(result, chord);
		}

		@Override
		public void visitTempo(final Tempo tempo) {
			result.addProperty("type", "tempo");
			writeCommon(result, tempo);
			result.addProperty("tempo", tempo.getTempo());
			result.add("base", duration(tempo.getBase()));
			result.add("text", tempo.getText() == null ? JsonNull.INSTANCE : new JsonPrimitive(tempo.getText()));
		}

		@Override
		public void visitDynamic(final Dynamic dynamic) {
			result.addProperty("type", "dynamic");
			writeCommon(result, dynamic);
			result.add("style", enumOrNull(dynamic.getStyle()));
			result.add("velocity", dynamic.isDefaultVelocity() ? JsonNull.INSTANCE
					: new JsonPrimitive(dynamic.getVelocity()));
			result.add("volume", dynamic.isVolumeOverridden() ? new JsonPrimitive(dynamic.getVolumeOverride())
					: JsonNull.INSTANCE);
		}

		@Override
		public void visitDynamicVariance(final DynamicVariance dynamicVariance) {
			result.addProperty("type", "dynamicVariance");
			writeCommon(result, dynamicVariance);
			result.addProperty("style", dynamicVariance.getStyle().name());
		}

		@Override
		public void visitSustainPedal(final SustainPedal sustainPedal) {
			result.addProperty("type", "sustainPedal");
			writeCommon(result, sustainPedal);
			result.addProperty("status", sustainPedal.getStatus().name());
		}

		@Override
		public void visitEnding(final Ending ending) {
			result.addProperty("type", "ending");
			writeCommon(result, ending);
			final JsonArray endings = new JsonArray();
			for (final String value : ending.getEndings()) {
				endings.add(value);
			}
			result.add("endings", endings);
			result.add("text", ending.getText() == null ? JsonNull.INSTANCE : new JsonPrimitive(ending.getText()));
			result.addProperty("nwcCompat", ending.isNwcCompat());
			result.addProperty("closedBracket", ending.isClosedBracket());
			result.addProperty("bracketHeight", ending.getBracketHeight());
			result.addProperty("verticalOffset", ending.getVerticalOffset());
		}

		@Override
		public void visitTempoVariance(final TempoVariance tempoVariance) {
			result.addProperty("type", "tempoVariance");
			writeCommon(result, tempoVariance);
			result.addProperty("style", tempoVariance.getStyle().name());
			result.addProperty("pause", tempoVariance.getPause());
			result.addProperty("justify", tempoVariance.getJustify().name());
			result.addProperty("placement", tempoVariance.getPlacement().name());
		}
		@Override
		public void visitInstrumentChange(final InstrumentChange instrumentChange) {
			result.addProperty("type", "instrumentChange");
			writeCommon(result, instrumentChange);
			writeInstrument(result, instrumentChange.getInstrument());
		}

		@Override
		public void visitMpc(final Mpc mpc) {
			result.addProperty("type", "mpc");
			writeCommon(result, mpc);
			result.addProperty("controller",
					mpc.getController() != null ? mpc.getController().name() : mpc.getRawController());
			result.addProperty("style", mpc.getStyle().name());
			result.addProperty("timeResolution", mpc.getTimeResolution().name());
			result.addProperty("sweepResolution", mpc.getSweepResolution());
			result.addProperty("placement", mpc.getPlacement().name());
			final JsonArray points = new JsonArray();
			for (final MpcPoint point : mpc.getPoints()) {
				final JsonObject p = new JsonObject();
				p.add("offset",
						point.getTimeOffset() == null ? JsonNull.INSTANCE : new JsonPrimitive(point.getTimeOffset()));
				p.addProperty("value", point.getValue());
				points.add(p);
			}
			result.add("points", points);
		}

		@Override
		public void visitRestChord(final RestChord restChord) {
			result.addProperty("type", "restChord");
			writeCommon(result, restChord);
			writeSounding(result, restChord.getChord());
			writeSecondVoice(result, restChord.getChord());
		}

		@Override
		public void visitFlow(final Flow flow) {
			result.addProperty("type", "flow");
			writeCommon(result, flow);
			result.addProperty("style", flow.getStyle().name());
			result.addProperty("justify", flow.getJustify().name());
		}

		@Override
		public void visitMarker(final Marker marker) {
			result.addProperty("type", "marker");
			writeCommon(result, marker);
			final JsonArray targets = new JsonArray();
			for (final MarkerTarget target : marker.getTargets()) {
				targets.add(target.name());
			}
			result.add("targets", targets);
		}

		@Override
		public void visitText(final Text text) {
			result.addProperty("type", "text");
			writeCommon(result, text);
			result.addProperty("text", text.getText());
			result.addProperty("font", text.getFont());
			result.addProperty("scale", text.getScale());
			result.addProperty("justify", text.getJustify().name());
			result.addProperty("placement", text.getPlacement().name());
		}

		@Override
		public void visitUserObject(final UserObject userObject) {
			result.addProperty("type", "userObject");
			writeCommon(result, userObject);
			result.addProperty("objectType", userObject.getObjectType());
			result.addProperty("objectClass", userObject.getObjectClass().name());
			final JsonArray properties = new JsonArray();
			for (final Map.Entry<String, String> entry : userObject.getProperties().entrySet()) {
				final JsonObject property = new JsonObject();
				property.addProperty("key", entry.getKey());
				property.addProperty("value", entry.getValue());
				properties.add(property);
			}
			result.add("properties", properties);
		}

	}

	public static VisibleElement fromJson(final JsonObject obj) {
		final String type = obj.get("type").getAsString();
		return switch (type) {
			case "note" -> readNote(obj);
			case "chord" -> readChord(obj);
			case "rest" -> readRest(obj);
			case "bar" -> readBar(obj);
			case "multiRestBar" -> readMultiRestBar(obj);
			case "boundary" -> readBoundary(obj);
			case "clef" -> readClef(obj);
			case "keySignature" -> readKeySignature(obj);
			case "timeSignature" -> readTimeSignature(obj);
			case "dynamic" -> readDynamic(obj);
			case "dynamicVariance" -> readDynamicVariance(obj);
			case "tempo" -> readTempo(obj);
			case "sustainPedal" -> readSustainPedal(obj);
			case "ending" -> readEnding(obj);
			case "text" -> readText(obj);
			case "tempoVariance" -> readTempoVariance(obj);
			case "instrumentChange" -> readInstrumentChange(obj);
			case "mpc" -> readMpc(obj);
			case "marker" -> readMarker(obj);
			case "flow" -> readFlow(obj);
			case "restChord" -> readRestChord(obj);
			case "userObject" -> readUserObject(obj);
			default -> throw new MgzFormatException("unknown element type " + type);
		};
	}

	private static Note readNote(final JsonObject obj) {
		final Note result = new Note();
		readCommon(obj, result);
		readSounding(obj, result);
		return result;
	}

	private static Chord readChord(final JsonObject obj) {
		final Chord result = new Chord();
		readCommon(obj, result);
		readSounding(obj, result);
		readSecondVoice(obj, result);
		return result;
	}

	private static Rest readRest(final JsonObject obj) {
		final Rest result = new Rest();
		readCommon(obj, result);
		result.setDuration(duration(obj.get("duration")));
		if (obj.has("slurDirection")) {
			result.setSlurDirection(SlurDirection.valueOf(obj.get("slurDirection").getAsString()));
		}
		if (obj.has("lyricNever")) {
			result.setLyricNever(obj.get("lyricNever").getAsBoolean());
		}
		if (obj.has("lyricMode")) {
			result.setLyricSyllableMode(LyricSyllableMode.valueOf(obj.get("lyricMode").getAsString()));
		}
		if (obj.has("extraDotSpacing")) {
			result.setExtraDotSpacing(obj.get("extraDotSpacing").getAsFloat());
		}
		return result;
	}

	private static Bar readBar(final JsonObject obj) {
		final Bar result = new Bar();
		readCommon(obj, result);
		readBar(obj, result);
		return result;
	}

	private static MultiRestBar readMultiRestBar(final JsonObject obj) {
		final MultiRestBar result = new MultiRestBar();
		readCommon(obj, result);
		readBar(obj, result);
		result.setBarCount(obj.get("barCount").getAsInt());
		result.setPrintOnce(obj.get("printOnce").getAsBoolean());
		result.setShowBars(obj.get("showBars").getAsBoolean());
		result.setShowRests(obj.get("showRests").getAsBoolean());
		return result;
	}

	private static Boundary readBoundary(final JsonObject obj) {
		final Boundary result = new Boundary();
		readCommon(obj, result);
		result.setStyle(BoundaryStyle.valueOf(obj.get("style").getAsString()));
		result.setWidth(obj.get("width").getAsInt());
		result.setSystemConnections(obj.get("systemConnections").getAsBoolean());
		result.setNewPage(obj.get("newPage").getAsBoolean());
		result.setUpper(obj.get("upper").getAsInt());
		result.setLower(obj.get("lower").getAsInt());
		return result;
	}

	private static Clef readClef(final JsonObject obj) {
		final Clef result = new Clef();
		readCommon(obj, result);
		result.setType(ClefType.valueOf(obj.get("clefType").getAsString()));
		result.setOctaveShift(ClefOctaveShift.valueOf(obj.get("octaveShift").getAsString()));
		return result;
	}

	private static KeySignature readKeySignature(final JsonObject obj) {
		final KeySignature result = new KeySignature();
		readCommon(obj, result);
		result.setTonic(Tonic.valueOf(obj.get("tonic").getAsString()));
		final JsonObject accidentals = obj.get("accidentals").getAsJsonObject();
		result.setB(Accidental.valueOf(accidentals.get("B").getAsString()));
		result.setE(Accidental.valueOf(accidentals.get("E").getAsString()));
		result.setA(Accidental.valueOf(accidentals.get("A").getAsString()));
		result.setD(Accidental.valueOf(accidentals.get("D").getAsString()));
		result.setG(Accidental.valueOf(accidentals.get("G").getAsString()));
		result.setC(Accidental.valueOf(accidentals.get("C").getAsString()));
		result.setF(Accidental.valueOf(accidentals.get("F").getAsString()));
		return result;
	}

	private static TimeSignature readTimeSignature(final JsonObject obj) {
		final TimeSignature result = new TimeSignature();
		readCommon(obj, result);
		result.setSig(TimeSig.valueOf(obj.get("sig").getAsString()));
		result.setBeats(obj.get("beats").getAsInt());
		result.setBeatValue(NoteDuration.valueOf(obj.get("beatValue").getAsString()));
		return result;
	}

	private static Dynamic readDynamic(final JsonObject obj) {
		final Dynamic result = new Dynamic();
		readCommon(obj, result);
		if (obj.get("style") != null && !obj.get("style").isJsonNull()) {
			result.setStyle(DynamicStyle.valueOf(obj.get("style").getAsString()));
		}
		if (obj.get("velocity") != null && !obj.get("velocity").isJsonNull()) {
			result.setVelocityOverride(obj.get("velocity").getAsInt());
		}
		if (obj.get("volume") != null && !obj.get("volume").isJsonNull()) {
			result.setVolumeOverride(obj.get("volume").getAsInt());
		}
		return result;
	}

	private static DynamicVariance readDynamicVariance(final JsonObject obj) {
		final DynamicVariance result = new DynamicVariance();
		readCommon(obj, result);
		if (obj.get("style") != null && !obj.get("style").isJsonNull()) {
			result.setStyle(DynamicVarianceStyle.valueOf(obj.get("style").getAsString()));
		}
		return result;
	}

	private static Tempo readTempo(final JsonObject obj) {
		final Tempo result = new Tempo();
		readCommon(obj, result);
		result.setTempo(obj.get("tempo").getAsInt());
		result.setBase(duration(obj.get("base")));
		if (obj.get("text") != null && !obj.get("text").isJsonNull()) {
			result.setText(obj.get("text").getAsString());
		}
		return result;
	}

	private static SustainPedal readSustainPedal(final JsonObject obj) {
		final SustainPedal result = new SustainPedal();
		readCommon(obj, result);
		result.setStatus(SustainPedal.Status.valueOf(obj.get("status").getAsString()));
		return result;
	}

	private static void writeCommon(final JsonObject obj, final VisibleElement element) {
		obj.add("visibility", enumOrNull(element.getVisibility()));
		obj.addProperty("wide", element.isWide());
		obj.add("color", element.getColor() == null ? JsonNull.INSTANCE : new JsonPrimitive(element.getColor()));
		final JsonArray positions = new JsonArray();
		for (int i = 0; i < element.getPositionCount(); i++) {
			positions.add(element.getPosition(i));
		}
		obj.add("positions", positions);
	}

	private static void readCommon(final JsonObject obj, final VisibleElement element) {
		if (obj.get("visibility") != null && !obj.get("visibility").isJsonNull()) {
			element.setVisibility(Visibility.valueOf(obj.get("visibility").getAsString()));
		}
		element.setWide(obj.get("wide").getAsBoolean());
		if (obj.get("color") != null && !obj.get("color").isJsonNull()) {
			element.setColor(obj.get("color").getAsString());
		}
		readPositions(obj.get("positions"), element);
	}

	private static void readPositions(final JsonElement positions, final VisibleElement element) {
		if (positions != null && positions.isJsonArray()) {
			final JsonArray array = positions.getAsJsonArray();
			final int count = Math.min(array.size(), element.getMaxPositionSize());
			for (int i = 0; i < count; i++) {
				element.setPosition(i, array.get(i).getAsFloat());
			}
		}
	}

	private static void writeSounding(final JsonObject obj, final SoundingElement element) {
		obj.add("duration", duration(element.getDuration()));
		final JsonArray articulations = new JsonArray();
		for (final Articulation articulation : element.getArticulations()) {
			articulations.add(articulation.name());
		}
		obj.add("articulations", articulations);
		obj.add("ties", booleans(element.getTiesCount(), element::isTie));
		obj.add("courtesyAccidentals", booleans(element.getCourtesyAccidentalsCount(),
				element::isCourtesyAccidental));
		obj.add("accidentals", accidentals(element));
		obj.addProperty("stemDirection", element.getStemDirection().name());
		obj.add("beamPosition", enumOrNull(element.getBeamPosition()));
		obj.add("stemLength",
				element.getStemLength() == null ? JsonNull.INSTANCE : new JsonPrimitive(element.getStemLength()));
		obj.addProperty("slurDirection", element.getSlurDirection().name());
		obj.addProperty("tieDirection", element.getTieDirection().name());
		obj.addProperty("slur", element.isSlur());
		obj.addProperty("tie", element.isTie());
		obj.addProperty("extraNoteSpace", element.getExtraNoteSpace());
		obj.addProperty("extraDotSpacing", element.getExtraDotSpacing());
		obj.addProperty("extraAccidentalSpace", element.getExtraAccidentalSpace());
		obj.addProperty("noLegerLines", element.isNoLegerLines());
		obj.add("noteheadColor", element.getNoteheadColor() == null ? JsonNull.INSTANCE
				: new JsonPrimitive(element.getNoteheadColor()));
		obj.addProperty("noteheadShape", element.getNoteheadShape().name());
		obj.addProperty("muted", element.isMuted());
		obj.addProperty("articulationsOnStem", element.isArticulationsOnStem());
		obj.addProperty("lyricNever", element.isLyricNever());
		obj.addProperty("lyricMode", element.getLyricSyllableMode().name());
		obj.add("hairPin", enumOrNull(element.getHairPin()));
	}

	private static Ending readEnding(final JsonObject obj) {
		final Ending result = new Ending();
		readCommon(obj, result);
		final List<String> endings = new ArrayList<>();
		for (final JsonElement ending : obj.get("endings").getAsJsonArray()) {
			endings.add(ending.getAsString());
		}
		result.setEndings(endings);
		if (obj.get("text") != null && !obj.get("text").isJsonNull()) {
			result.setText(obj.get("text").getAsString());
		}
		if (obj.has("nwcCompat")) {
			result.setNwcCompat(obj.get("nwcCompat").getAsBoolean());
		}
		if (obj.has("closedBracket")) {
			result.setClosedBracket(obj.get("closedBracket").getAsBoolean());
		}
		if (obj.has("bracketHeight")) {
			result.setBracketHeight(obj.get("bracketHeight").getAsInt());
		}
		if (obj.has("verticalOffset")) {
			result.setVerticalOffset(obj.get("verticalOffset").getAsInt());
		}
		return result;
	}

	private static TempoVariance readTempoVariance(final JsonObject obj) {
		final TempoVariance result = new TempoVariance();
		readCommon(obj, result);
		if (obj.has("style")) {
			result.setStyle(TempoVarianceStyle.valueOf(obj.get("style").getAsString()));
		}
		if (obj.has("pause")) {
			result.setPause(obj.get("pause").getAsInt());
		}
		if (obj.has("justify")) {
			result.setJustify(TextJustify.valueOf(obj.get("justify").getAsString()));
		}
		if (obj.has("placement")) {
			result.setPlacement(TextPlacement.valueOf(obj.get("placement").getAsString()));
		}
		return result;
	}

	private static InstrumentChange readInstrumentChange(final JsonObject obj) {
		final InstrumentChange result = new InstrumentChange();
		readCommon(obj, result);
		readInstrument(obj, result.getInstrument());
		return result;
	}

	private static Mpc readMpc(final JsonObject obj) {
		final Mpc result = new Mpc();
		readCommon(obj, result);
		if (obj.has("controller")) {
			final String controller = obj.get("controller").getAsString();
			final MpcController parsed = MpcController.of(controller);
			if (parsed == null) {
				result.setRawController(controller);
			} else {
				result.setController(parsed);
			}
		}
		if (obj.has("style")) {
			result.setStyle(MpcStyle.valueOf(obj.get("style").getAsString()));
		}
		if (obj.has("timeResolution")) {
			result.setTimeResolution(NoteDuration.valueOf(obj.get("timeResolution").getAsString()));
		}
		if (obj.has("sweepResolution")) {
			result.setSweepResolution(obj.get("sweepResolution").getAsInt());
		}
		if (obj.has("placement")) {
			result.setPlacement(TextPlacement.valueOf(obj.get("placement").getAsString()));
		}
		if (obj.has("points")) {
			result.clearPoints();
			for (final JsonElement element : obj.get("points").getAsJsonArray()) {
				final JsonObject point = element.getAsJsonObject();
				final Integer offset = point.get("offset") == null || point.get("offset").isJsonNull() ? null
						: point.get("offset").getAsInt();
				result.addPoint(new MpcPoint(offset, point.get("value").getAsInt()));
			}
		}
		return result;
	}

	private static void writeInstrument(final JsonObject obj, final StaffInstrument instrument) {
		obj.add("name", instrument.getName() == null ? JsonNull.INSTANCE : new JsonPrimitive(instrument.getName()));
		obj.addProperty("sendPatch", instrument.isSendPatch());
		obj.addProperty("patch", instrument.getPatch());
		obj.addProperty("sendBankSelect", instrument.isSendBankSelect());
		obj.addProperty("bankMSB", instrument.getBankMSB());
		obj.addProperty("bankLSB", instrument.getBankLSB());
		obj.addProperty("transposition", instrument.getTransposition());
		obj.addProperty("pitchBendRangeEnabled", instrument.isPitchBendRangeEnabled());
		obj.addProperty("pitchBendRange", instrument.getPitchBendRange());
		final JsonObject dynVel = new JsonObject();
		for (final Dynamics dynamics : Dynamics.values()) {
			dynVel.addProperty(dynamics.name(), instrument.getDynVel(dynamics));
		}
		obj.add("dynVel", dynVel);
	}

	private static void readInstrument(final JsonObject obj, final StaffInstrument instrument) {
		if (obj.has("name") && !obj.get("name").isJsonNull()) {
			instrument.setName(obj.get("name").getAsString());
		}
		if (obj.has("sendPatch")) {
			instrument.setSendPatch(obj.get("sendPatch").getAsBoolean());
		}
		if (obj.has("patch")) {
			instrument.setPatch(obj.get("patch").getAsInt());
		}
		if (obj.has("sendBankSelect")) {
			instrument.setSendBankSelect(obj.get("sendBankSelect").getAsBoolean());
		}
		if (obj.has("bankMSB")) {
			instrument.setBankMSB(obj.get("bankMSB").getAsInt());
		}
		if (obj.has("bankLSB")) {
			instrument.setBankLSB(obj.get("bankLSB").getAsInt());
		}
		if (obj.has("transposition")) {
			instrument.setTransposition(obj.get("transposition").getAsInt());
		}
		if (obj.has("pitchBendRangeEnabled")) {
			instrument.setPitchBendRangeEnabled(obj.get("pitchBendRangeEnabled").getAsBoolean());
		}
		if (obj.has("pitchBendRange")) {
			instrument.setPitchBendRange(obj.get("pitchBendRange").getAsInt());
		}
		final JsonElement dynVel = obj.get("dynVel");
		if (dynVel != null && dynVel.isJsonObject()) {
			final JsonObject map = dynVel.getAsJsonObject();
			for (final Dynamics dynamics : Dynamics.values()) {
				if (map.has(dynamics.name())) {
					instrument.setDynVel(dynamics, map.get(dynamics.name()).getAsInt());
				}
			}
		}
	}

	private static RestChord readRestChord(final JsonObject obj) {
		final RestChord result = new RestChord();
		readCommon(obj, result);
		readSounding(obj, result.getChord());
		readSecondVoice(obj, result.getChord());
		return result;
	}

	private static Flow readFlow(final JsonObject obj) {
		final Flow result = new Flow();
		readCommon(obj, result);
		result.setStyle(FlowStyle.valueOf(obj.get("style").getAsString()));
		result.setJustify(TextJustify.valueOf(obj.get("justify").getAsString()));
		return result;
	}

	private static Marker readMarker(final JsonObject obj) {
		final Marker result = new Marker();
		readCommon(obj, result);
		final JsonArray targets = obj.getAsJsonArray("targets");
		if (targets != null) {
			final EnumSet<MarkerTarget> set = EnumSet.noneOf(MarkerTarget.class);
			for (int i = 0; i < targets.size(); i++) {
				set.add(MarkerTarget.valueOf(targets.get(i).getAsString()));
			}
			result.setTargets(set);
		}
		return result;
	}

	private static Text readText(final JsonObject obj) {
		final Text result = new Text();
		readCommon(obj, result);
		result.setText(obj.get("text").getAsString());
		if (obj.has("font")) {
			result.setFont(obj.get("font").getAsString());
		}
		if (obj.has("scale")) {
			result.setScale(obj.get("scale").getAsFloat());
		}
		if (obj.has("justify")) {
			result.setJustify(TextJustify.valueOf(obj.get("justify").getAsString()));
		}
		if (obj.has("placement")) {
			result.setPlacement(TextPlacement.valueOf(obj.get("placement").getAsString()));
		}
		return result;
	}

	private static UserObject readUserObject(final JsonObject obj) {
		final UserObject result = new UserObject();
		readCommon(obj, result);
		if (obj.has("objectType") && !obj.get("objectType").isJsonNull()) {
			result.setObjectType(obj.get("objectType").getAsString());
		}
		if (obj.has("objectClass") && !obj.get("objectClass").isJsonNull()) {
			result.setObjectClass(UserObjectClass.valueOf(obj.get("objectClass").getAsString()));
		}
		final JsonArray properties = obj.getAsJsonArray("properties");
		if (properties != null) {
			for (final JsonElement element : properties) {
				final JsonObject property = element.getAsJsonObject();
				result.setProperty(property.get("key").getAsString(),
						property.get("value").isJsonNull() ? null : property.get("value").getAsString());
			}
		}
		return result;
	}

	private static void readSounding(final JsonObject obj, final SoundingElement element) {
		element.setDuration(duration(obj.get("duration")));
		for (final JsonElement articulation : obj.get("articulations").getAsJsonArray()) {
			element.addArticulation(Articulation.valueOf(articulation.getAsString()));
		}
		final JsonArray ties = obj.get("ties").getAsJsonArray();
		for (int i = 0; i < ties.size(); i++) {
			element.setTie(i, ties.get(i).getAsBoolean());
		}
		final JsonArray courtesies = obj.get("courtesyAccidentals").getAsJsonArray();
		for (int i = 0; i < courtesies.size(); i++) {
			element.setCourtesyAccidental(i, courtesies.get(i).getAsBoolean());
		}
		final JsonArray accidentals = obj.get("accidentals").getAsJsonArray();
		for (int i = 0; i < accidentals.size(); i++) {
			final JsonElement accidental = accidentals.get(i);
			element.setAccidental(i, accidental.isJsonNull() ? null : Accidental.valueOf(accidental.getAsString()));
		}
		element.setStemDirection(StemDirection.valueOf(obj.get("stemDirection").getAsString()));
		if (obj.get("beamPosition") != null && !obj.get("beamPosition").isJsonNull()) {
			element.setBeamPosition(BeamPosition.valueOf(obj.get("beamPosition").getAsString()));
		}
		if (obj.get("stemLength") != null && !obj.get("stemLength").isJsonNull()) {
			element.setStemLength(obj.get("stemLength").getAsFloat());
		}
		element.setSlurDirection(SlurDirection.valueOf(obj.get("slurDirection").getAsString()));
		element.setTieDirection(TieDirection.valueOf(obj.get("tieDirection").getAsString()));
		element.setSlur(obj.get("slur").getAsBoolean());
		element.setTie(obj.get("tie").getAsBoolean());
		element.setExtraNoteSpace(obj.get("extraNoteSpace").getAsFloat());
		if (obj.has("extraDotSpacing")) {
			element.setExtraDotSpacing(obj.get("extraDotSpacing").getAsFloat());
		}
		if (obj.has("extraAccidentalSpace")) {
			element.setExtraAccidentalSpace(obj.get("extraAccidentalSpace").getAsFloat());
		}
		if (obj.has("noLegerLines")) {
			element.setNoLegerLines(obj.get("noLegerLines").getAsBoolean());
		}
		if (obj.has("noteheadColor") && !obj.get("noteheadColor").isJsonNull()) {
			element.setNoteheadColor(obj.get("noteheadColor").getAsString());
		}
		if (obj.has("noteheadShape") && !obj.get("noteheadShape").isJsonNull()) {
			element.setNoteheadShape(NoteheadShape.valueOf(obj.get("noteheadShape").getAsString()));
		}
		element.setMuted(obj.get("muted").getAsBoolean());
		if (obj.has("articulationsOnStem")) {
			element.setArticulationsOnStem(obj.get("articulationsOnStem").getAsBoolean());
		}
		if (obj.has("lyricNever")) {
			element.setLyricNever(obj.get("lyricNever").getAsBoolean());
		}
		if (obj.has("lyricMode")) {
			element.setLyricSyllableMode(LyricSyllableMode.valueOf(obj.get("lyricMode").getAsString()));
		}
		if (obj.has("hairPin") && !obj.get("hairPin").isJsonNull()) {
			element.setHairPin(HairPin.valueOf(obj.get("hairPin").getAsString()));
		}
	}

	private static void writeSecondVoice(final JsonObject obj, final Chord chord) {
		obj.add("duration2", duration(chord.getDuration2()));
		final JsonArray positions = new JsonArray();
		for (int i = 0; i < chord.getPosition2Count(); i++) {
			positions.add(chord.getPosition2(i));
		}
		obj.add("positions2", positions);
		obj.add("ties2", booleans(chord.getTies2Count(), chord::isTie2));
		obj.add("courtesyAccidentals2", booleans(chord.getCourtesyAccidentals2Count(),
				chord::isCourtesyAccidental2));
		obj.add("accidentals2", accidentals2(chord));
	}

	private static void readSecondVoice(final JsonObject obj, final Chord chord) {
		final JsonElement duration2 = obj.get("duration2");
		if (duration2 != null && !duration2.isJsonNull()) {
			chord.setDuration2(duration(duration2));
		}
		final JsonElement positions = obj.get("positions2");
		if (positions != null && positions.isJsonArray()) {
			final JsonArray array = positions.getAsJsonArray();
			for (int i = 0; i < array.size(); i++) {
				chord.setPosition2(i, array.get(i).getAsFloat());
			}
		}
		final JsonArray ties = obj.get("ties2").getAsJsonArray();
		for (int i = 0; i < ties.size(); i++) {
			chord.setTie2(i, ties.get(i).getAsBoolean());
		}
		final JsonArray courtesies = obj.get("courtesyAccidentals2").getAsJsonArray();
		for (int i = 0; i < courtesies.size(); i++) {
			chord.setCourtesyAccidental2(i, courtesies.get(i).getAsBoolean());
		}
		final JsonArray accidentals = obj.get("accidentals2").getAsJsonArray();
		for (int i = 0; i < accidentals.size(); i++) {
			final JsonElement accidental = accidentals.get(i);
			chord.setAccidental2(i,
					accidental.isJsonNull() ? null : Accidental.valueOf(accidental.getAsString()));
		}
	}

	private static void writeBar(final JsonObject obj, final Bar bar) {
		obj.addProperty("style", bar.getStyle().name());
		obj.addProperty("sysBreak", bar.isSysBreak());
		obj.addProperty("excludeFromBarCount", bar.isExcludeFromBarCount());
	}

	private static void readBar(final JsonObject obj, final Bar bar) {
		bar.setStyle(BarStyle.valueOf(obj.get("style").getAsString()));
		bar.setSysBreak(obj.get("sysBreak").getAsBoolean());
		bar.setExcludeFromBarCount(obj.get("excludeFromBarCount").getAsBoolean());
	}

	@FunctionalInterface
	private interface BooleanGetter {
		boolean get(int index);
	}

	private static JsonArray booleans(final int count, final BooleanGetter getter) {
		final JsonArray result = new JsonArray();
		for (int i = 0; i < count; i++) {
			result.add(getter.get(i));
		}
		return result;
	}

	private static JsonArray accidentals(final SoundingElement element) {
		final JsonArray result = new JsonArray();
		for (int i = 0; i < element.getAccidentalsCount(); i++) {
			final Accidental accidental = element.getAccidental(i);
			result.add(accidental == null ? JsonNull.INSTANCE : new JsonPrimitive(accidental.name()));
		}
		return result;
	}

	private static JsonArray accidentals2(final Chord chord) {
		final JsonArray result = new JsonArray();
		for (int i = 0; i < chord.getAccidentals2Count(); i++) {
			final Accidental accidental = chord.getAccidental2(i);
			result.add(accidental == null ? JsonNull.INSTANCE : new JsonPrimitive(accidental.name()));
		}
		return result;
	}

	static JsonElement duration(final Duration duration) {
		if (duration == null) {
			return JsonNull.INSTANCE;
		}
		final JsonObject result = new JsonObject();
		result.addProperty("duration", duration.getDuration().name());
		result.addProperty("dotted", duration.getDotted());
		result.addProperty("tupletDivisor", duration.getTupletDivisor());
		result.add("tupletPosition", enumOrNull(duration.getTupletPosition()));
		if (duration.getTupletDivisor() > 1 || duration.getTupletTime() > 1
				|| duration.getTupletPosition() != null) {
			result.addProperty("tupletTime", duration.getTupletTime());
		}
		return result;
	}

	static Duration duration(final JsonElement element) {
		final Duration result = new Duration();
		if (element == null || element.isJsonNull() || !element.isJsonObject()) {
			return result;
		}
		final JsonObject obj = element.getAsJsonObject();
		if (obj.get("duration") != null && !obj.get("duration").isJsonNull()) {
			result.setDuration(NoteDuration.valueOf(obj.get("duration").getAsString()));
		}
		if (obj.get("dotted") != null && !obj.get("dotted").isJsonNull()) {
			result.setDotted(obj.get("dotted").getAsInt());
		}
		if (obj.get("tupletDivisor") != null && !obj.get("tupletDivisor").isJsonNull()) {
			result.setTupletDivisor(obj.get("tupletDivisor").getAsInt());
		}
		if (obj.get("tupletPosition") != null && !obj.get("tupletPosition").isJsonNull()) {
			result.setTupletPosition(TupletPosition.valueOf(obj.get("tupletPosition").getAsString()));
		}
		if (obj.get("tupletTime") != null && !obj.get("tupletTime").isJsonNull()) {
			result.setTupletTime(obj.get("tupletTime").getAsInt());
		} else if (result.getTupletDivisor() > 1) {
			result.setTupletTime(Duration.legacyTupletTime(result.getTupletDivisor()));
		}
		return result;
	}

	private static JsonElement enumOrNull(final Enum<?> value) {
		return value == null ? JsonNull.INSTANCE : new JsonPrimitive(value.name());
	}

}
