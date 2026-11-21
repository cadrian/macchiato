package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import javax.swing.Action;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public class ToggleLayeringModeAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	private final BooleanSupplier isSelectedSupplier;
	private final Consumer<Boolean> onToggleConsumer;

	public ToggleLayeringModeAction(final BooleanSupplier isSelectedSupplier, final Consumer<Boolean> onToggleConsumer) {
		super(ActionId.VIEW_LAYERING_MODE, "Allow Layering in Edit Mode");
		this.isSelectedSupplier = isSelectedSupplier;
		this.onToggleConsumer = onToggleConsumer;
		withDescription("Allow Layering in Edit Mode");
	}

	public void syncState() {
		if (isSelectedSupplier != null) {
			putValue(Action.SELECTED_KEY, isSelectedSupplier.getAsBoolean());
		}
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		if (isSelectedSupplier != null && onToggleConsumer != null) {
			final boolean current = isSelectedSupplier.getAsBoolean();
			final boolean next = !current;
			putValue(Action.SELECTED_KEY, next);
			onToggleConsumer.accept(next);
		}
	}

}
