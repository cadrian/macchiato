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

import javax.swing.JComboBox;
import javax.swing.JSpinner;

import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.LyricSyllableMode;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.SlurDirection;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class RestDialog extends ElementDialog {

	private static final long serialVersionUID = 1L;

	private final NoteDuration initialDuration;
	private final JSpinner verticalOffset = DialogSupport.doubleSpinner(0.0, -1000.0, 1000.0, 0.5);
	private final JSpinner extraDotSpacing = DialogSupport.doubleSpinner(0.0, -100.0, 100.0, 0.5);
	private final JComboBox<LabeledValue<SlurDirection>> slurDirection;
	private final JComboBox<LabeledValue<LyricSyllableMode>> lyric = DialogSupport.enumCombo(
			LyricSyllableMode.values(), LyricSyllableMode::getLabel);
	private final VisibilityPanel visibility = new VisibilityPanel();
	private final Rest existing;

	public RestDialog(final Window parent, final Rest existing) {
		this(parent, existing, existing != null ? existing.getDuration().getDuration() : NoteDuration.QUARTER);
	}

	public RestDialog(final Window parent, final Rest existing, final NoteDuration initialDuration) {
		super(parent, "Rest");
		this.existing = existing;
		this.initialDuration = initialDuration == null ? NoteDuration.QUARTER : initialDuration;

		slurDirection = DialogSupport.enumCombo(SlurDirection.values(), DialogSupport::directionLabel);
		if (existing == null) {
			DialogSupport.select(slurDirection, SlurDirection.AUTO);
			DialogSupport.select(lyric, LyricSyllableMode.DEFAULT);
			visibility.load(Visibility.DEFAULT, null);
		} else {
			verticalOffset.setValue(Double.valueOf(existing.getPosition(0)));
			extraDotSpacing.setValue(Double.valueOf(existing.getExtraDotSpacing()));
			DialogSupport.select(slurDirection, existing.getSlurDirection());
			DialogSupport.select(lyric, existing.getLyricSyllableMode());
			visibility.load(existing);
		}

		final FormPanel form = new FormPanel();
		form.addRow("Vertical Offset", verticalOffset);
		form.addRow("Extra Dot Spacing", extraDotSpacing);
		form.addRow("Slur Direction", slurDirection);
		form.addRow("Lyric Syllable", lyric);
		addTab("Rests", form);
		addTab("Visibility", visibility);
	}

	@Override
	protected boolean apply() {
		return true;
	}

	@Override
	public Rest getElement() {
		final Rest result = new Rest();
		final Duration restDuration = new Duration();
		if (existing != null) {
			restDuration.setDuration(existing.getDuration().getDuration());
			restDuration.setDotted(existing.getDuration().getDotted());
			restDuration.setTupletDivisor(existing.getDuration().getTupletDivisor());
			restDuration.setTupletTime(existing.getDuration().getTupletTime());
			restDuration.setTupletPosition(existing.getDuration().getTupletPosition());
		} else {
			restDuration.setDuration(initialDuration);
		}
		result.setDuration(restDuration);
		result.setPosition(0, ((Number) verticalOffset.getValue()).floatValue());
		result.setExtraDotSpacing(((Number) extraDotSpacing.getValue()).floatValue());
		result.setSlurDirection(DialogSupport.selected(slurDirection));
		result.setLyricSyllableMode(DialogSupport.selected(lyric));
		visibility.applyTo(result);
		if (existing != null) {
			result.setWide(existing.isWide());
		}
		return result;
	}

}
