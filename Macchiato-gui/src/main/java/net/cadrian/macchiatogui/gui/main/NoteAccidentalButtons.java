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
import javax.swing.ButtonModel;
import javax.swing.JToggleButton;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Accidental;

public class NoteAccidentalButtons {

	private static class Button extends JToggleButton {

		private static final long serialVersionUID = -4148419360851981766L;

		private final Accidental accidental;

		Button(final ApplicationContext context, final String glyph, final Accidental accidental) {
			super();
			this.accidental = accidental;
			setIcon(new SmuflIcon(glyph, context.getMusicFont().getFont(20.0), 20, 28, 15));
			putClientProperty("JButton.buttonType", "toolBarButton");
			setMargin(new Insets(2, 4, 2, 4));
			setFocusable(false);
			setPreferredSize(new Dimension(26, 32));
		}

		public Accidental getAccidental() {
			return accidental;
		}

	}

	// SMuFL codepoints for standard accidentals
	private static final String[] SMUFL_ACCIDENTAL_GLYPHS = { "\uE261", // 1: Natural
			"\uE262", // 2: Sharp
			"\uE260", // 3: Flat
			"\uE263", // 4: Double sharp
			"\uE264" // 5: Double flat
	};

	private final Map<Accidental, Button> buttonsMap = new EnumMap<>(Accidental.class);
	private final Button[] buttons = new Button[5];
	private final JToggleButton courtesyButton;

	// Custom ButtonGroup allowing toggle-off behavior for the currently active
	// button
	private static class ClearableButtonGroup extends ButtonGroup {
		private static final long serialVersionUID = 1L;

		@Override
		public void setSelected(final ButtonModel m, final boolean b) {
			if (m == getSelection() && !b) {
				clearSelection();
			} else {
				super.setSelected(m, b);
			}
		}

		void clear() {
			clearSelection();
		}
	}

	private final ClearableButtonGroup buttonGroup = new ClearableButtonGroup();
	private Accidental insertAccidental;
	private boolean insertCourtesy;

	NoteAccidentalButtons(final ApplicationContext context) {
		final Accidental[] accidentals = Accidental.values();
		for (int i = 0; i < 5; i++) {
			buttons[i] = new Button(context, SMUFL_ACCIDENTAL_GLYPHS[i], accidentals[i]);
			buttonGroup.add(buttons[i]);
			buttonsMap.put(accidentals[i], buttons[i]);
		}
		final String parens = context.getMusicFont().getGlyph("accidentalParensLeft").getCharacter() + " "
				+ context.getMusicFont().getGlyph("accidentalParensRight").getCharacter();
		courtesyButton = new JToggleButton();
		courtesyButton.setIcon(new SmuflIcon(parens, context.getMusicFont().getFont(20.0), 20, 28, 15));
		courtesyButton.setToolTipText("Courtesy Accidental");
		courtesyButton.putClientProperty("JButton.buttonType", "toolBarButton");
		courtesyButton.setMargin(new Insets(2, 4, 2, 4));
		courtesyButton.setFocusable(false);
		courtesyButton.setPreferredSize(new Dimension(26, 32));
		select(null);
	}

	List<JToggleButton> getButtons() {
		return List.of(buttons[0], buttons[1], buttons[2], buttons[3], buttons[4], courtesyButton);
	}

	public void setEnabled(final boolean enabled) {
		for (final JToggleButton button : buttons) {
			button.setEnabled(enabled);
		}
		courtesyButton.setEnabled(enabled);
	}

	void setSelectionHandler(final Consumer<Accidental> handler) {
		for (final Button button : buttons) {
			button.addActionListener(e -> handler.accept(button.getAccidental()));
		}
	}

	void setCourtesyHandler(final Runnable handler) {
		courtesyButton.addActionListener(e -> handler.run());
	}

	/**
	 * Toggles the next-entry accidental and displays it. Independent of a selection
	 * state display.
	 */
	public void select(final Accidental accidental) {
		if (accidental == null || insertAccidental == accidental) {
			insertAccidental = null;
		} else {
			insertAccidental = accidental;
		}
		showSelection(insertAccidental);
	}

	/** Displays the requested accidental, or clears all buttons for none/mixed. */
	public void showSelection(final Accidental accidental) {
		if (accidental == null) {
			buttonGroup.clear();
		} else {
			buttonsMap.get(accidental).setSelected(true);
		}
	}

	public Accidental getSelectedAccidental() {
		return insertAccidental;
	}

	public void toggleCourtesy() {
		insertCourtesy = !insertCourtesy;
		showCourtesy(insertCourtesy);
	}

	public void showCourtesy(final boolean courtesy) {
		courtesyButton.setSelected(courtesy);
	}

	public boolean isCourtesySelected() {
		return insertCourtesy;
	}
}