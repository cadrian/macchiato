package net.cadrian.macchiatogui.gui.menu;

import java.awt.event.KeyEvent;

import javax.swing.JMenu;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.action.ActionId;
import net.cadrian.macchiatogui.gui.action.ActionRegistry;

public class NotesMenu extends JMenu {

	private static final long serialVersionUID = -1636032395979831892L;

	public NotesMenu(final ApplicationContext context) {
		super("Notes");
		setMnemonic(KeyEvent.VK_N);

		final ActionRegistry reg = context.getActionRegistry();
		add(reg.get(ActionId.NOTE_COLOR));

		final JMenu durationsMenu = new JMenu("Durations");
		durationsMenu.setMnemonic(KeyEvent.VK_D);
		durationsMenu.add(reg.get(ActionId.NOTE_DURATION_WHOLE));
		durationsMenu.add(reg.get(ActionId.NOTE_DURATION_HALF));
		durationsMenu.add(reg.get(ActionId.NOTE_DURATION_QUARTER));
		durationsMenu.add(reg.get(ActionId.NOTE_DURATION_EIGHTH));
		durationsMenu.add(reg.get(ActionId.NOTE_DURATION_SIXTEENTH));
		durationsMenu.add(reg.get(ActionId.NOTE_DURATION_THIRTYSECOND));
		durationsMenu.add(reg.get(ActionId.NOTE_DURATION_SIXTYFOURTH));
		durationsMenu.addSeparator();
		durationsMenu.add(reg.get(ActionId.NOTE_DURATION_GRACE));
		add(durationsMenu);

		final JMenu accidentalsMenu = new JMenu("Accidentals");
		accidentalsMenu.setMnemonic(KeyEvent.VK_A);
		accidentalsMenu.add(reg.get(ActionId.NOTE_ACCIDENTAL_NATURAL));
		accidentalsMenu.add(reg.get(ActionId.NOTE_ACCIDENTAL_FLAT));
		accidentalsMenu.add(reg.get(ActionId.NOTE_ACCIDENTAL_SHARP));
		accidentalsMenu.add(reg.get(ActionId.NOTE_ACCIDENTAL_DOUBLE_FLAT));
		accidentalsMenu.add(reg.get(ActionId.NOTE_ACCIDENTAL_DOUBLE_SHARP));
		accidentalsMenu.addSeparator();
		accidentalsMenu.add(reg.get(ActionId.NOTE_ACCIDENTAL_COURTESY));
		add(accidentalsMenu);
		add(reg.get(ActionId.NOTE_NOTEHEAD));

		addSeparator();

		add(reg.get(ActionId.NOTE_DYNAMICS_CRESCENDO));
		add(reg.get(ActionId.NOTE_DYNAMICS_DIMINUENDO));

		addSeparator();

		add(reg.get(ActionId.NOTE_ARTICULATION_ACCENT));
		add(reg.get(ActionId.NOTE_ARTICULATION_DOT));
		add(reg.get(ActionId.NOTE_ARTICULATION_DOUBLE_DOT));
		add(reg.get(ActionId.NOTE_ARTICULATION_MARCATO));
		add(reg.get(ActionId.NOTE_ARTICULATION_SLUR));
		add(reg.get(ActionId.NOTE_ARTICULATION_STACCATISSIMO));
		add(reg.get(ActionId.NOTE_ARTICULATION_STACCATO));
		add(reg.get(ActionId.NOTE_ARTICULATION_TENUTO));
		add(reg.get(ActionId.NOTE_ARTICULATION_TIE));

		addSeparator();

		add(reg.get(ActionId.NOTE_STEM_UP));
		add(reg.get(ActionId.NOTE_STEM_DOWN));
	}

}
