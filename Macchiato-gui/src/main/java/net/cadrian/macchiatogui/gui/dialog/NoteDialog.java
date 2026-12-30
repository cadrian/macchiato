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
package net.cadrian.macchiatogui.gui.dialog;

import java.awt.Window;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JSpinner;

import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Articulation;
import net.cadrian.macchiatogui.nwc.model.BeamPosition;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.LyricSyllableMode;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.NoteheadShape;
import net.cadrian.macchiatogui.nwc.model.SlurDirection;
import net.cadrian.macchiatogui.nwc.model.SoundingElement;
import net.cadrian.macchiatogui.nwc.model.TieDirection;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class NoteDialog extends ElementDialog {

	private static final long serialVersionUID = 1L;

	private final float initialPosition;
	private final NoteDuration initialDuration;
	private final Accidental initialAccidental;

	private final JSpinner extraAccidentalSpace = DialogSupport.doubleSpinner(0.0, -100.0, 100.0, 0.5);
	private final JSpinner extraNoteSpace = DialogSupport.doubleSpinner(0.0, 0.0, 100.0, 0.5);
	private final JSpinner extraDotSpacing = DialogSupport.doubleSpinner(0.0, -100.0, 100.0, 0.5);
	private final JCheckBox overrideStemLength = new JCheckBox("Override Stem Length");
	private final JSpinner stemLength = DialogSupport.doubleSpinner(7.0, 0.0, 100.0, 0.5);
	private final JCheckBox beamGroupStart = new JCheckBox("Beam group start");
	private final JComboBox<LabeledValue<SlurDirection>> slurDirection;
	private final JComboBox<LabeledValue<TieDirection>> tieDirection;
	private final JComboBox<LabeledValue<LyricSyllableMode>> lyric = DialogSupport.enumCombo(
			LyricSyllableMode.values(), LyricSyllableMode::getLabel);
	private final JCheckBox muted = new JCheckBox("Muted");
	private final JCheckBox noLegerLines = new JCheckBox("No Leger Lines");
	private final JCheckBox articulationsOnStem = new JCheckBox("Use stem for articulations");
	private final ColorSwatchCombo noteheadColor = new ColorSwatchCombo();
	private final JComboBox<LabeledValue<NoteheadShape>> noteheadShape = DialogSupport.enumCombo(
			NoteheadShape.values(), NoteheadShape::getLabel);
	private final VisibilityPanel visibility = new VisibilityPanel();
	private final SoundingElement existing;

	public NoteDialog(final Window parent, final SoundingElement existing, final float initialPosition,
			final NoteDuration initialDuration, final Accidental initialAccidental) {
		super(parent, existing instanceof Chord ? "Chord" : "Note");
		this.existing = existing;
		this.initialPosition = initialPosition;
		this.initialDuration = initialDuration == null ? NoteDuration.QUARTER : initialDuration;
		this.initialAccidental = initialAccidental == null ? Accidental.NATURAL : initialAccidental;

		slurDirection = DialogSupport.enumCombo(SlurDirection.values(), DialogSupport::directionLabel);
		tieDirection = DialogSupport.enumCombo(TieDirection.values(), DialogSupport::directionLabel);

		if (existing == null) {
			DialogSupport.select(slurDirection, SlurDirection.AUTO);
			DialogSupport.select(tieDirection, TieDirection.AUTO);
			DialogSupport.select(lyric, LyricSyllableMode.DEFAULT);
			DialogSupport.select(noteheadShape, NoteheadShape.STANDARD);
			visibility.load(Visibility.DEFAULT, null);
		} else {
			load(existing);
		}
		overrideStemLength.addActionListener(e -> stemLength.setEnabled(overrideStemLength.isSelected()));
		stemLength.setEnabled(overrideStemLength.isSelected());

		final FormPanel form = new FormPanel();
		form.addRow("Extra Accidental", extraAccidentalSpace);
		form.addRow("Extra Note Spacing", extraNoteSpace);
		form.addWide(overrideStemLength);
		form.addRow("Stem Length", stemLength);
		form.addRow("Extra Dot Spacing", extraDotSpacing);
		form.addWide(muted);
		form.addWide(noLegerLines);
		form.addWide(articulationsOnStem);
		form.addWide(beamGroupStart);
		form.addRow("Slur Direction", slurDirection);
		form.addRow("Tie Direction", tieDirection);
		form.addRow("Lyric Syllable", lyric);
		form.addRow("Notehead Shape", noteheadShape);
		form.addRow("Notehead Color", noteheadColor);
		addTab("Notes", form);
		addTab("Visibility", visibility);
	}

	private void load(final SoundingElement source) {
		extraAccidentalSpace.setValue(Double.valueOf(source.getExtraAccidentalSpace()));
		extraNoteSpace.setValue(Double.valueOf(source.getExtraNoteSpace()));
		extraDotSpacing.setValue(Double.valueOf(source.getExtraDotSpacing()));
		overrideStemLength.setSelected(source.getStemLength() != null);
		stemLength.setValue(source.getStemLength() == null ? Double.valueOf(7.0)
				: Double.valueOf(source.getStemLength()));
		beamGroupStart.setSelected(source.getBeamPosition() == BeamPosition.FIRST);
		DialogSupport.select(slurDirection, source.getSlurDirection());
		DialogSupport.select(tieDirection, source.getTieDirection());
		DialogSupport.select(lyric, source.getLyricSyllableMode());
		muted.setSelected(source.isMuted());
		noLegerLines.setSelected(source.isNoLegerLines());
		articulationsOnStem.setSelected(source.isArticulationsOnStem());
		noteheadColor.selectColor(source.getNoteheadColor());
		DialogSupport.select(noteheadShape, source.getNoteheadShape());
		visibility.load(source);
	}

	@Override
	protected boolean apply() {
		return true;
	}

	@Override
	public SoundingElement getElement() {
		final SoundingElement result;
		if (existing instanceof final Chord source) {
			final Chord chord = new Chord();
			copyCommon(source, chord);
			final int count = source.getPositionCount();
			for (int i = 0; i < count; i++) {
				chord.insertFirstNote(i, source.getPosition(i), source.getAccidental(i), source.isTie(i),
						source.isCourtesyAccidental(i));
			}
			final int secondaryCount = source.getPosition2Count();
			for (int i = 0; i < secondaryCount; i++) {
				chord.setPosition2(i, source.getPosition2(i));
				chord.setTie2(i, source.isTie2(i));
				chord.setAccidental2(i, source.getAccidental2(i));
				chord.setCourtesyAccidental2(i, source.isCourtesyAccidental2(i));
			}
			if (source.getDuration2() != null) {
				chord.setDuration2(copyDuration(source.getDuration2()));
			}
			chord.setWide(source.isWide());
			result = chord;
		} else if (existing instanceof final Note source) {
			final Note note = new Note();
			copyCommon(source, note);
			note.setPosition(0, source.getPositionCount() > 0 ? source.getPosition(0) : 0f);
			note.setAccidental(0, source.getPositionCount() > 0 ? source.getAccidental(0) : null);
			note.setCourtesyAccidental(0, source.getPositionCount() > 0 && source.isCourtesyAccidental(0));
			note.replaceTie(0, source.getPositionCount() > 0 && source.isTie(0));
			note.setWide(source.isWide());
			result = note;
		} else {
			final Note note = new Note();
			final Duration noteDuration = new Duration();
			noteDuration.setDuration(initialDuration);
			note.setDuration(noteDuration);
			note.setPosition(0, initialPosition);
			note.setAccidental(0, initialAccidental);
			result = note;
		}
		applyDialogFields(result, existing);
		visibility.applyTo(result);
		return result;
	}

	private void copyCommon(final SoundingElement source, final SoundingElement target) {
		target.setDuration(copyDuration(source.getDuration()));
		for (final Articulation articulation : source.getArticulations()) {
			target.addArticulation(articulation);
		}
		target.setStemDirection(source.getStemDirection());
		target.setBeamPosition(source.getBeamPosition());
		target.setStemLength(source.getStemLength());
		target.setSlurDirection(source.getSlurDirection());
		target.setTieDirection(source.getTieDirection());
		target.setSlur(source.isSlur());
		target.setTie(source.isTie());
		target.setExtraNoteSpace(source.getExtraNoteSpace());
		target.setExtraDotSpacing(source.getExtraDotSpacing());
		target.setExtraAccidentalSpace(source.getExtraAccidentalSpace());
		target.setNoLegerLines(source.isNoLegerLines());
		target.setNoteheadColor(source.getNoteheadColor());
		target.setNoteheadShape(source.getNoteheadShape());
		target.setMuted(source.isMuted());
		target.setArticulationsOnStem(source.isArticulationsOnStem());
		target.setLyricSyllableMode(source.getLyricSyllableMode());
		target.setHairPin(source.getHairPin());
	}

	private static Duration copyDuration(final Duration source) {
		final Duration result = new Duration();
		if (source != null) {
			result.setDuration(source.getDuration());
			result.setDotted(source.getDotted());
			result.setTupletDivisor(source.getTupletDivisor());
			result.setTupletTime(source.getTupletTime());
			result.setTupletPosition(source.getTupletPosition());
		}
		return result;
	}

	private void applyDialogFields(final SoundingElement target, final SoundingElement source) {
		if (beamGroupStart.isSelected()) {
			target.setBeamPosition(BeamPosition.FIRST);
		} else if (source != null && source.getBeamPosition() == BeamPosition.FIRST) {
			target.setBeamPosition(null);
		}
		target.setStemLength(overrideStemLength.isSelected()
				? Float.valueOf(((Number) stemLength.getValue()).floatValue())
				: null);
		target.setSlurDirection(DialogSupport.selected(slurDirection));
		target.setTieDirection(DialogSupport.selected(tieDirection));
		target.setExtraNoteSpace(((Number) extraNoteSpace.getValue()).floatValue());
		target.setExtraDotSpacing(((Number) extraDotSpacing.getValue()).floatValue());
		target.setExtraAccidentalSpace(((Number) extraAccidentalSpace.getValue()).floatValue());
		target.setNoLegerLines(noLegerLines.isSelected());
		target.setNoteheadColor(noteheadColor.getColor());
		target.setNoteheadShape(DialogSupport.selected(noteheadShape));
		target.setMuted(muted.isSelected());
		target.setArticulationsOnStem(articulationsOnStem.isSelected());
		target.setLyricSyllableMode(DialogSupport.selected(lyric));
	}

}
