package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import javax.swing.Action;
import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public class ToggleViewerModeAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	private final BooleanSupplier isSelectedSupplier;
	private final Consumer<Boolean> onToggleConsumer;

	public ToggleViewerModeAction(final BooleanSupplier isSelectedSupplier, final Consumer<Boolean> onToggleConsumer) {
		super(ActionId.VIEW_VIEWER_MODE, "Viewer Mode");
		this.isSelectedSupplier = isSelectedSupplier;
		this.onToggleConsumer = onToggleConsumer;
		withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0));
		withDescription("Viewer Mode");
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
