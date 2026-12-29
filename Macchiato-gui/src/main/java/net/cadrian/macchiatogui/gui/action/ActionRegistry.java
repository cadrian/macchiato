package net.cadrian.macchiatogui.gui.action;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.Action;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public class ActionRegistry {

	private final Map<String, Action> actions = new LinkedHashMap<>();

	public void register(final Action action) {
		final String id = actionId(action);
		if (actions.containsKey(id)) {
			throw new IllegalArgumentException("Action already registered for id: " + id);
		}
		actions.put(id, action);
	}

	/**
	 * Replaces a previously registered {@link StubAction} with its real
	 * implementation, preserving the original registration order. Intended for
	 * explicit frame-level completion of the stubs registered by
	 * {@code ActionInitializer}.
	 */
	public void overrideStub(final Action action) {
		final String id = actionId(action);
		final Action existing = actions.get(id);
		if (!(existing instanceof StubAction)) {
			throw new IllegalArgumentException("No registered stub action to override for id: " + id);
		}
		actions.put(id, action);
	}

	private static String actionId(final Action action) {
		if (action instanceof final BaseAction base) {
			return base.getId();
		}
		final Object id = action.getValue(Action.ACTION_COMMAND_KEY);
		if (id != null) {
			return id.toString();
		}
		throw new IllegalArgumentException("Action must be a BaseAction or have ACTION_COMMAND_KEY set");
	}

	public Action get(final String id) {
		final Action action = actions.get(id);
		if (action == null) {
			throw new IllegalArgumentException("No action registered for id: " + id);
		}
		return action;
	}

	@SuppressWarnings("unchecked")
	public <T extends Action> T get(final String id, final Class<T> type) {
		final Action action = get(id);
		if (!type.isInstance(action)) {
			throw new ClassCastException("Action " + id + " is of type " + action.getClass() + ", expected " + type);
		}
		return (T) action;
	}

	public boolean has(final String id) {
		return actions.containsKey(id);
	}

	public Collection<Action> getAll() {
		return Collections.unmodifiableCollection(actions.values());
	}

	public void setActiveEditor(final ScoreEditor editor) {
		for (final Action action : actions.values()) {
			if (action instanceof EditorAction editorAction) {
				editorAction.setEditor(editor);
			}
		}
	}

	public void installKeyBindings(final InputMap inputMap, final ActionMap actionMap) {
		for (final Action action : actions.values()) {
			final String id;
			if (action instanceof BaseAction base) {
				id = base.getId();
				for (final KeyStroke secondary : base.getSecondaryKeyStrokes()) {
					inputMap.put(secondary, id);
				}
			} else {
				id = (String) action.getValue(Action.ACTION_COMMAND_KEY);
			}
			final KeyStroke accelerator = (KeyStroke) action.getValue(Action.ACCELERATOR_KEY);
			if (accelerator != null && id != null) {
				inputMap.put(accelerator, id);
			}
			if (id != null) {
				actionMap.put(id, action);
			}
		}
	}

}
