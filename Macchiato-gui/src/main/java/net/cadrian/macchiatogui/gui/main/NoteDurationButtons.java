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
package net.cadrian.macchiatogui.gui.main;

import java.awt.Dimension;
import java.awt.Insets;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.ButtonGroup;
import javax.swing.JToggleButton;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;

public class NoteDurationButtons {

	private static class Button extends JToggleButton {

		private static final long serialVersionUID = -4148419360851981766L;

		private final NoteDuration duration;

		Button(final ApplicationContext context, final String glyph, final NoteDuration duration) {
			super();
			this.duration = duration;
			setIcon(new SmuflIcon(glyph, context.getMusicFont().getFont(18.0), 20, 26, 20));
			putClientProperty("JButton.buttonType", "toolBarButton");
			setMargin(new Insets(2, 4, 2, 4));
			setFocusable(false);
			setPreferredSize(new Dimension(26, 32));
		}

		public NoteDuration getDuration() {
			return duration;
		}

	}

	// SMuFL codepoints for note durations (individual notes / stem up)
	private static final String[] SMUFL_NOTE_GLYPHS = { "\uE1D2", // 1: Whole note
			"\uE1D3", // 2: Half note
			"\uE1D5", // 3: Quarter note
			"\uE1D7", // 4: Eighth note
			"\uE1D9", // 5: 16th note
			"\uE1DB", // 6: 32nd note
			"\uE1DD" // 7: 64th note
	};

	private static class ClearableButtonGroup extends ButtonGroup {
		private static final long serialVersionUID = 1L;

		void clear() {
			clearSelection();
		}
	}

	private final Map<NoteDuration, Button> buttonsMap = new EnumMap<>(NoteDuration.class);
	private final Button[] buttons = new Button[7];
	private final ClearableButtonGroup buttonGroup = new ClearableButtonGroup();
	private NoteDuration insertDuration = NoteDuration.QUARTER;

	NoteDurationButtons(final ApplicationContext context) {
		final NoteDuration[] noteDurations = NoteDuration.values();
		for (int i = 0; i < 7; i++) {
			buttons[i] = new Button(context, SMUFL_NOTE_GLYPHS[i], noteDurations[i]);
			buttonGroup.add(buttons[i]);
			buttonsMap.put(noteDurations[i], buttons[i]);
		}
		select(null);
	}

	List<JToggleButton> getButtons() {
		return List.of(buttons);
	}

	public void setEnabled(final boolean enabled) {
		for (final JToggleButton button : buttons) {
			button.setEnabled(enabled);
		}
	}

	void setSelectionHandler(final Consumer<NoteDuration> handler) {
		for (final Button button : buttons) {
			button.addActionListener(e -> handler.accept(button.getDuration()));
		}
	}

	/**
	 * Updates the next-entry duration and displays it. Independent of a selection
	 * state display.
	 */
	public void select(final NoteDuration noteDuration) {
		insertDuration = noteDuration == null ? NoteDuration.QUARTER : noteDuration;
		showSelection(insertDuration);
	}

	/** Displays the requested duration, or clears all buttons for mixed/none. */
	public void showSelection(final NoteDuration noteDuration) {
		if (noteDuration == null) {
			buttonGroup.clear();
		} else {
			buttonsMap.get(noteDuration).setSelected(true);
		}
	}

	public NoteDuration getSelectedDuration() {
		return insertDuration;
	}

}