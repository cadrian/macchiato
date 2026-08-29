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
package net.cadrian.macchiatogui.gui.menu;

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.JCheckBoxMenuItem;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.HairPin;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.StemDirection;

public class NotesMenu extends JMenu {

	private static final long serialVersionUID = -1636032395979831892L;

	private final JMenuItem colorItem;
	private final JCheckBoxMenuItem wholeItem;
	private final JCheckBoxMenuItem halfItem;
	private final JCheckBoxMenuItem quarterItem;
	private final JCheckBoxMenuItem eighthItem;
	private final JCheckBoxMenuItem sixteenthItem;
	private final JCheckBoxMenuItem thirtySecondItem;
	private final JCheckBoxMenuItem sixtyFourthItem;
	private final JCheckBoxMenuItem graceItem;
	private final JCheckBoxMenuItem naturalItem;
	private final JCheckBoxMenuItem flatItem;
	private final JCheckBoxMenuItem sharpItem;
	private final JCheckBoxMenuItem doubleFlatItem;
	private final JCheckBoxMenuItem doubleSharpItem;
	private final JCheckBoxMenuItem courtesyAccidentalItem;
	private final JCheckBoxMenuItem crescendoItem;
	private final JCheckBoxMenuItem diminuendoItem;
	private final JCheckBoxMenuItem accentItem;
	private final JCheckBoxMenuItem dotItem;
	private final JCheckBoxMenuItem doubleDotItem;
	private final JCheckBoxMenuItem marcatoItem;
	private final JCheckBoxMenuItem slurItem;
	private final JCheckBoxMenuItem staccatissimoItem;
	private final JCheckBoxMenuItem staccatoItem;
	private final JCheckBoxMenuItem tenutoItem;
	private final JCheckBoxMenuItem tieItem;
	private final JCheckBoxMenuItem stemUpItem;
	private final JCheckBoxMenuItem stemDownItem;

	NotesMenu(final ApplicationContext context) {
		super("Notes");
		setMnemonic(KeyEvent.VK_N);

		colorItem = new JMenuItem("Color…", KeyEvent.VK_C);
		colorItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SLASH, 0));
		colorItem.setEnabled(false);

		final JMenu durationsMenu = new JMenu("Durations");
		durationsMenu.setMnemonic(KeyEvent.VK_D);
		wholeItem = new JCheckBoxMenuItem("Whole", false);
		wholeItem.setMnemonic(KeyEvent.VK_W);
		wholeItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_1, 0));
		wholeItem.addActionListener(
				e -> context.getNotesActions().setNoteDuration(wholeItem.isSelected() ? NoteDuration.WHOLE : null));
		wholeItem.setEnabled(false);
		durationsMenu.add(wholeItem);
		halfItem = new JCheckBoxMenuItem("Half", false);
		halfItem.setMnemonic(KeyEvent.VK_H);
		halfItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_2, 0));
		halfItem.addActionListener(
				e -> context.getNotesActions().setNoteDuration(halfItem.isSelected() ? NoteDuration.HALF : null));
		halfItem.setEnabled(false);
		durationsMenu.add(halfItem);
		quarterItem = new JCheckBoxMenuItem("Quarter", false);
		quarterItem.setMnemonic(KeyEvent.VK_Q);
		quarterItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_3, 0));
		quarterItem.addActionListener(
				e -> context.getNotesActions().setNoteDuration(quarterItem.isSelected() ? NoteDuration.QUARTER : null));
		quarterItem.setEnabled(false);
		durationsMenu.add(quarterItem);
		eighthItem = new JCheckBoxMenuItem("Eighth", false);
		eighthItem.setMnemonic(KeyEvent.VK_E);
		eighthItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_4, 0));
		eighthItem.addActionListener(
				e -> context.getNotesActions().setNoteDuration(eighthItem.isSelected() ? NoteDuration.EIGHTH : null));
		eighthItem.setEnabled(false);
		durationsMenu.add(eighthItem);
		sixteenthItem = new JCheckBoxMenuItem("Sixteenth", false);
		sixteenthItem.setMnemonic(KeyEvent.VK_S);
		sixteenthItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_5, 0));
		sixteenthItem.addActionListener(e -> context.getNotesActions()
				.setNoteDuration(sixteenthItem.isSelected() ? NoteDuration.SIXTEENTH : null));
		sixteenthItem.setEnabled(false);
		durationsMenu.add(sixteenthItem);
		thirtySecondItem = new JCheckBoxMenuItem("Thirty-Second", false);
		thirtySecondItem.setMnemonic(KeyEvent.VK_T);
		thirtySecondItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_6, 0));
		thirtySecondItem.addActionListener(e -> context.getNotesActions()
				.setNoteDuration(thirtySecondItem.isSelected() ? NoteDuration.THIRTY_SECOND : null));
		thirtySecondItem.setEnabled(false);
		durationsMenu.add(thirtySecondItem);
		sixtyFourthItem = new JCheckBoxMenuItem("Sixty-Fourth", false);
		sixtyFourthItem.setMnemonic(KeyEvent.VK_X);
		sixtyFourthItem.addActionListener(e -> context.getNotesActions()
				.setNoteDuration(sixtyFourthItem.isSelected() ? NoteDuration.SIXTY_FOURTH : null));
		sixtyFourthItem.setEnabled(false);
		durationsMenu.add(sixtyFourthItem);
		durationsMenu.addSeparator();
		graceItem = new JCheckBoxMenuItem("Grace", false);
		graceItem.setMnemonic(KeyEvent.VK_G);
		graceItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_EQUALS, 0));
		graceItem.addActionListener(e -> context.getNotesActions().setGraceNote(graceItem.isSelected()));
		graceItem.setEnabled(false);
		durationsMenu.add(graceItem);
		add(durationsMenu);

		// TODO later
		// final JMenuItem noteHeadsItem = new JMenu("Note Heads");
		// noteHeadsItem.setMnemonic(KeyEvent.VK_H);

		final JMenu accidentalsMenu = new JMenu("Accidentals");
		accidentalsMenu.setMnemonic(KeyEvent.VK_A);
		naturalItem = new JCheckBoxMenuItem("Natural", false);
		naturalItem.setMnemonic(KeyEvent.VK_N);
		naturalItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_7, 0));
		naturalItem.addActionListener(
				e -> context.getNotesActions().setAccidental(naturalItem.isSelected() ? Accidental.NATURAL : null));
		naturalItem.setEnabled(false);
		accidentalsMenu.add(naturalItem);
		flatItem = new JCheckBoxMenuItem("Flat", false);
		flatItem.setMnemonic(KeyEvent.VK_F);
		flatItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_8, 0));
		flatItem.addActionListener(
				e -> context.getNotesActions().setAccidental(flatItem.isSelected() ? Accidental.FLAT : null));
		flatItem.setEnabled(false);
		accidentalsMenu.add(flatItem);
		sharpItem = new JCheckBoxMenuItem("Sharp", false);
		sharpItem.setMnemonic(KeyEvent.VK_S);
		sharpItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_9, 0));
		sharpItem.addActionListener(
				e -> context.getNotesActions().setAccidental(sharpItem.isSelected() ? Accidental.SHARP : null));
		sharpItem.setEnabled(false);
		accidentalsMenu.add(sharpItem);
		doubleFlatItem = new JCheckBoxMenuItem("Double Flat", false);
		doubleFlatItem.setMnemonic(KeyEvent.VK_L);
		doubleFlatItem.addActionListener(e -> context.getNotesActions()
				.setAccidental(doubleFlatItem.isSelected() ? Accidental.DOUBLE_FLAT : null));
		doubleFlatItem.setEnabled(false);
		accidentalsMenu.add(doubleFlatItem);
		doubleSharpItem = new JCheckBoxMenuItem("Double Sharp", false);
		doubleSharpItem.setMnemonic(KeyEvent.VK_H);
		doubleSharpItem.addActionListener(e -> context.getNotesActions()
				.setAccidental(doubleSharpItem.isSelected() ? Accidental.DOUBLE_SHARP : null));
		doubleSharpItem.setEnabled(false);
		accidentalsMenu.add(doubleSharpItem);
		accidentalsMenu.addSeparator();
		courtesyAccidentalItem = new JCheckBoxMenuItem("Courtesy Accidental", false);
		courtesyAccidentalItem.setMnemonic(KeyEvent.VK_C);
		courtesyAccidentalItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_LEFT_PARENTHESIS, 0));
		courtesyAccidentalItem.setEnabled(false);
		add(accidentalsMenu);

		addSeparator();

		crescendoItem = new JCheckBoxMenuItem("Crescendo", false);
		crescendoItem.setMnemonic(KeyEvent.VK_R);
		crescendoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_LESS, 0));
		crescendoItem.addActionListener(
				e -> context.getNotesActions().setHairPin(crescendoItem.isSelected() ? HairPin.CRESCENDO : null));
		crescendoItem.setEnabled(false);
		add(crescendoItem);
		diminuendoItem = new JCheckBoxMenuItem("Diminuendo", false);
		diminuendoItem.setMnemonic(KeyEvent.VK_I);
		diminuendoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_GREATER, 0));
		diminuendoItem.addActionListener(
				e -> context.getNotesActions().setHairPin(diminuendoItem.isSelected() ? HairPin.DIMINUENDO : null));
		diminuendoItem.setEnabled(false);
		add(diminuendoItem);

		addSeparator();

		accentItem = new JCheckBoxMenuItem("Accent", false);
		accentItem.setMnemonic(KeyEvent.VK_E);
		accentItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_EXCLAMATION_MARK, 0));
		accentItem.addActionListener(e -> context.getNotesActions().setAccent(accentItem.isSelected()));
		accentItem.setEnabled(false);
		add(accentItem);
		dotItem = new JCheckBoxMenuItem("Dot", false);
		dotItem.setMnemonic(KeyEvent.VK_O);
		dotItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_PERIOD, 0));
		dotItem.addActionListener(e -> context.getNotesActions().setDot(dotItem.isSelected()));
		dotItem.setEnabled(false);
		add(dotItem);
		doubleDotItem = new JCheckBoxMenuItem("Double Dot", false);
		doubleDotItem.setMnemonic(KeyEvent.VK_O);
		doubleDotItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_COLON, 0));
		doubleDotItem.addActionListener(e -> context.getNotesActions().setDoubleDot(doubleDotItem.isSelected()));
		doubleDotItem.setEnabled(false);
		add(doubleDotItem);
		marcatoItem = new JCheckBoxMenuItem("Marcato", false);
		marcatoItem.setMnemonic(KeyEvent.VK_M);
		marcatoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_CIRCUMFLEX, 0));
		marcatoItem.addActionListener(e -> context.getNotesActions().setMarcato(marcatoItem.isSelected()));
		marcatoItem.setEnabled(false);
		add(marcatoItem);
		slurItem = new JCheckBoxMenuItem("Slur", false);
		slurItem.setMnemonic(KeyEvent.VK_S);
		slurItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_SEMICOLON, 0));
		slurItem.addActionListener(e -> context.getNotesActions().setSlur(slurItem.isSelected()));
		slurItem.setEnabled(false);
		add(slurItem);
		staccatissimoItem = new JCheckBoxMenuItem("Staccatissimo", false);
		staccatissimoItem.setMnemonic(KeyEvent.VK_S);
		staccatissimoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_QUOTE, 0));
		staccatissimoItem
				.addActionListener(e -> context.getNotesActions().setStaccatissimo(staccatissimoItem.isSelected()));
		staccatissimoItem.setEnabled(false);
		add(staccatissimoItem);
		staccatoItem = new JCheckBoxMenuItem("Staccato", false);
		staccatoItem.setMnemonic(KeyEvent.VK_S);
		staccatoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_COMMA, 0));
		staccatoItem.addActionListener(e -> context.getNotesActions().setStaccato(staccatoItem.isSelected()));
		staccatoItem.setEnabled(false);
		add(staccatoItem);
		tenutoItem = new JCheckBoxMenuItem("Tenuto", false);
		tenutoItem.setMnemonic(KeyEvent.VK_T);
		tenutoItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_UNDERSCORE, 0));
		tenutoItem.addActionListener(e -> context.getNotesActions().setTenuto(tenutoItem.isSelected()));
		tenutoItem.setEnabled(false);
		add(tenutoItem);
		tieItem = new JCheckBoxMenuItem("Tie", false);
		tieItem.setMnemonic(KeyEvent.VK_T);
		tieItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_SLASH, 0));
		tieItem.addActionListener(e -> context.getNotesActions().setTie(tieItem.isSelected()));
		tieItem.setEnabled(false);

		addSeparator();

		stemUpItem = new JCheckBoxMenuItem("Stem Up", false);
		stemUpItem.setMnemonic(KeyEvent.VK_M);
		stemUpItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_UP, InputEvent.SHIFT_DOWN_MASK));
		stemUpItem.addActionListener(e -> context.getNotesActions()
				.setStemDirection(stemUpItem.isSelected() ? StemDirection.UP : StemDirection.AUTO));
		stemUpItem.setEnabled(false);
		add(stemUpItem);
		stemDownItem = new JCheckBoxMenuItem("Stem Down", false);
		stemDownItem.setMnemonic(KeyEvent.VK_M);
		stemDownItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, InputEvent.SHIFT_DOWN_MASK));
		stemDownItem.addActionListener(e -> context.getNotesActions()
				.setStemDirection(stemDownItem.isSelected() ? StemDirection.DOWN : StemDirection.AUTO));
		stemDownItem.setEnabled(false);
		add(stemDownItem);

		// TODO later: persistent tools
	}

	public JMenuItem getColorItem() {
		return colorItem;
	}

	public JCheckBoxMenuItem getWholeItem() {
		return wholeItem;
	}

	public JCheckBoxMenuItem getHalfItem() {
		return halfItem;
	}

	public JCheckBoxMenuItem getQuarterItem() {
		return quarterItem;
	}

	public JCheckBoxMenuItem getEighthItem() {
		return eighthItem;
	}

	public JCheckBoxMenuItem getSixteenthItem() {
		return sixteenthItem;
	}

	public JCheckBoxMenuItem getThirtySecondItem() {
		return thirtySecondItem;
	}

	public JCheckBoxMenuItem getSixtyFourthItem() {
		return sixtyFourthItem;
	}

	public JCheckBoxMenuItem getGraceItem() {
		return graceItem;
	}

	public JCheckBoxMenuItem getNaturalItem() {
		return naturalItem;
	}

	public JCheckBoxMenuItem getFlatItem() {
		return flatItem;
	}

	public JCheckBoxMenuItem getSharpItem() {
		return sharpItem;
	}

	public JCheckBoxMenuItem getDoubleFlatItem() {
		return doubleFlatItem;
	}

	public JCheckBoxMenuItem getDoubleSharpItem() {
		return doubleSharpItem;
	}

	public JCheckBoxMenuItem getCourtesyAccidentalItem() {
		return courtesyAccidentalItem;
	}

	public JCheckBoxMenuItem getCrescendoItem() {
		return crescendoItem;
	}

	public JCheckBoxMenuItem getDiminuendoItem() {
		return diminuendoItem;
	}

	public JCheckBoxMenuItem getAccentItem() {
		return accentItem;
	}

	public JCheckBoxMenuItem getDotItem() {
		return dotItem;
	}

	public JCheckBoxMenuItem getDoubleDotItem() {
		return doubleDotItem;
	}

	public JCheckBoxMenuItem getMarcatoItem() {
		return marcatoItem;
	}

	public JCheckBoxMenuItem getSlurItem() {
		return slurItem;
	}

	public JCheckBoxMenuItem getStaccatissimoItem() {
		return staccatissimoItem;
	}

	public JCheckBoxMenuItem getStaccatoItem() {
		return staccatoItem;
	}

	public JCheckBoxMenuItem getTenutoItem() {
		return tenutoItem;
	}

	public JCheckBoxMenuItem getTieItem() {
		return tieItem;
	}

	public JCheckBoxMenuItem getStemUpItem() {
		return stemUpItem;
	}

	public JCheckBoxMenuItem getStemDownItem() {
		return stemDownItem;
	}

}
