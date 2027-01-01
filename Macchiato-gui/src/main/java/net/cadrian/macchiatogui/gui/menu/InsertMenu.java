package net.cadrian.macchiatogui.gui.menu;

import java.awt.event.KeyEvent;

import javax.swing.JMenu;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.action.ActionId;
import net.cadrian.macchiatogui.gui.action.ActionRegistry;

public class InsertMenu extends JMenu {

	private static final long serialVersionUID = 8925004778615856474L;

	public InsertMenu(final ApplicationContext context) {
		super("Insert");
		setMnemonic(KeyEvent.VK_I);

		final ActionRegistry reg = context.getActionRegistry();
		add(reg.get(ActionId.ENTER_NOTE));
		add(reg.get(ActionId.INSERT_REST));
		add(reg.get(ActionId.ENTER_CHORD));
		add(reg.get(ActionId.ENTER_SECONDARY_CHORD));
		addSeparator();
		add(reg.get(ActionId.INSERT_BAR_LINE));
		add(reg.get(ActionId.INSERT_MULTI_MEASURE_REST));
		add(reg.get(ActionId.INSERT_SPACER));
		add(reg.get(ActionId.INSERT_BOUNDARY_CHANGE));
		add(reg.get(ActionId.INSERT_MARKER));
		add(reg.get(ActionId.INSERT_BAR_LINE_DECORATED));
		addSeparator();
		add(reg.get(ActionId.INSERT_CLEF));
		add(reg.get(ActionId.INSERT_DYNAMIC));
		add(reg.get(ActionId.INSERT_DYNAMIC_VARIANCE));
		add(reg.get(ActionId.INSERT_FLOW_DIRECTION));
		add(reg.get(ActionId.INSERT_KEY_SIGNATURE));
		add(reg.get(ActionId.INSERT_PERFORMANCE_STYLE));
		add(reg.get(ActionId.INSERT_SPECIAL_ENDING));
		add(reg.get(ActionId.INSERT_SUSTAIN_PEDAL));
		add(reg.get(ActionId.INSERT_TEMPO));
		add(reg.get(ActionId.INSERT_TEMPO_VARIANCE));
		add(reg.get(ActionId.INSERT_TIME_SIGNATURE));
		add(reg.get(ActionId.INSERT_TEXT));
		addSeparator();
		add(reg.get(ActionId.INSERT_INSTRUMENT_CHANGE));
		add(reg.get(ActionId.INSERT_MPC));
		add(reg.get(ActionId.INSERT_OBJECT));
	}

}
