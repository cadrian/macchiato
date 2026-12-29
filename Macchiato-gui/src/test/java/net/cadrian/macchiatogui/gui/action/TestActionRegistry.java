package net.cadrian.macchiatogui.gui.action;

import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.Action;
import javax.swing.ActionMap;
import javax.swing.ComponentInputMap;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.ScoreEditor;
import net.cadrian.macchiatogui.nwc.model.Articulation;

public class TestActionRegistry {

	@Test
	public void actionMetadataAndBindingsConfigureStatefulAction() {
		final boolean[] selected = { false };
		final ToggleBinding binding = new ToggleBinding(() -> selected[0], value -> selected[0] = value);
		final ActionMetadata metadata = new ActionMetadata("noteAccent", "Accent", KeyEvent.VK_E,
				KeyStroke.getKeyStroke(KeyEvent.VK_EXCLAMATION_MARK, 0));
		final NoteAttributeAction action = new NoteAttributeAction(Articulation.ACCENT, metadata, binding);
		Assert.assertEquals("noteAccent", action.getId());
		Assert.assertEquals("Accent", action.getValue(Action.NAME));
		Assert.assertEquals(KeyEvent.VK_E, action.getValue(Action.MNEMONIC_KEY));
		Assert.assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_EXCLAMATION_MARK, 0),
				action.getValue(Action.ACCELERATOR_KEY));
		action.syncState();
		Assert.assertFalse((Boolean) action.getValue(Action.SELECTED_KEY));
		binding.setSelected(true);
		Assert.assertTrue(selected[0]);
		action.syncState();
		Assert.assertTrue((Boolean) action.getValue(Action.SELECTED_KEY));
		Assert.assertTrue(binding.canToggle());
		Assert.assertTrue(binding.hasSupplier());
		final int[] dots = { 1 };
		final IntBinding dotsBinding = new IntBinding(() -> dots[0], value -> dots[0] = value);
		Assert.assertTrue(dotsBinding.canUpdate());
		Assert.assertEquals(1, dotsBinding.get());
		dotsBinding.set(2);
		Assert.assertEquals(2, dots[0]);
	}

	@Test
	public void testRegistrationAndLookup() {
		final ActionRegistry registry = new ActionRegistry();
		final StubAction stub = new StubAction("testId", "Test Action");
		registry.register(stub);

		Assert.assertTrue(registry.has("testId"));
		Assert.assertFalse(registry.has("nonExistent"));
		Assert.assertEquals(stub, registry.get("testId"));
	}

	@Test(expected = IllegalArgumentException.class)
	public void testGetThrowsOnMissing() {
		final ActionRegistry registry = new ActionRegistry();
		registry.get("nonExistent");
	}

	@Test
	public void duplicateRegistrationIsRejected() {
		final ActionRegistry registry = new ActionRegistry();
		registry.register(new StubAction("dup", "Stub"));
		try {
			registry.register(new StubAction("dup", "Another"));
			Assert.fail("duplicate register must fail");
		} catch (final IllegalArgumentException expected) {
			Assert.assertTrue(expected.getMessage().contains("dup"));
		}
	}

	@Test
	public void overrideStubReplacesStubInPlace() {
		final ActionRegistry registry = new ActionRegistry();
		final StubAction stub = new StubAction("target", "Stub");
		final StubAction other = new StubAction("other", "Other");
		registry.register(stub);
		registry.register(other);
		final BaseAction real = new BaseAction("target", "Real") {
			@Override
			public void actionPerformed(final ActionEvent e) {
			}
		};

		registry.overrideStub(real);

		Assert.assertEquals(real, registry.get("target"));
		Assert.assertEquals(java.util.List.of(real, other), new java.util.ArrayList<>(registry.getAll()));
	}

	@Test
	public void overrideStubDoesNotReplaceRealAction() {
		final ActionRegistry registry = new ActionRegistry();
		final BaseAction first = new BaseAction("real", "First") {
			@Override
			public void actionPerformed(final ActionEvent e) {
			}
		};
		final BaseAction second = new BaseAction("real", "Second") {
			@Override
			public void actionPerformed(final ActionEvent e) {
			}
		};
		registry.register(first);
		try {
			registry.overrideStub(second);
			Assert.fail("overrideStub must require a stub");
		} catch (final IllegalArgumentException expected) {
			Assert.assertTrue(expected.getMessage().contains("real"));
		}
		Assert.assertEquals(first, registry.get("real"));
	}

	@Test(expected = IllegalArgumentException.class)
	public void overrideStubRequiresRegisteredStub() {
		final ActionRegistry registry = new ActionRegistry();
		final BaseAction real = new BaseAction("missing", "Real") {
			@Override
			public void actionPerformed(final ActionEvent e) {
			}
		};
		registry.overrideStub(real);
	}

	@Test
	public void testStubActionIsDisabled() {
		final StubAction stub = new StubAction("stubId", "Stub");
		Assert.assertFalse(stub.isEnabled());
		Assert.assertEquals("stubId", stub.getId());
		Assert.assertEquals("Stub", stub.getValue(Action.NAME));
	}

	@Test
	public void testActionInitializerRegistersStandardActions() {
		final ActionRegistry registry = new ActionRegistry();
		final ApplicationContext context = new ApplicationContext();
		ActionInitializer.initialize(registry, context);

		Assert.assertNotNull(registry.get(ActionId.CURSOR_UP));
		Assert.assertNotNull(registry.get(ActionId.CURSOR_DOWN));
		Assert.assertNotNull(registry.get(ActionId.CURSOR_LEFT));
		Assert.assertNotNull(registry.get(ActionId.CURSOR_RIGHT));
		Assert.assertNotNull(registry.get(ActionId.CURSOR_LEFT_BAR));
		Assert.assertNotNull(registry.get(ActionId.CURSOR_RIGHT_BAR));
		Assert.assertNotNull(registry.get(ActionId.CURSOR_HOME));
		Assert.assertNotNull(registry.get(ActionId.CURSOR_END));

		Assert.assertNotNull(registry.get(ActionId.ENTER_NOTE));
		Assert.assertNotNull(registry.get(ActionId.ENTER_CHORD));
		Assert.assertNotNull(registry.get(ActionId.EDIT_REMOVE_LEFT_ELEMENT));
		Assert.assertNotNull(registry.get(ActionId.EDIT_REMOVE_CHORD_NOTE));

		Assert.assertNotNull(registry.get(ActionId.NOTE_DURATION_WHOLE));
		Assert.assertNotNull(registry.get(ActionId.NOTE_DURATION_EIGHTH));
		Assert.assertNotNull(registry.get(ActionId.NOTE_ACCIDENTAL_SHARP));

		Assert.assertNotNull(registry.get(ActionId.EDIT_UNDO));
		Assert.assertNotNull(registry.get(ActionId.EDIT_REDO));
		Assert.assertNotNull(registry.get(ActionId.VIEW_ZOOM_IN));
		Assert.assertNotNull(registry.get(ActionId.VIEW_ZOOM_DIALOG));
		Assert.assertNotNull(registry.get(ActionId.HELP_HELP));

		for (final String insertId : new String[] { ActionId.INSERT_REST, ActionId.INSERT_BAR_LINE,
				ActionId.INSERT_BAR_LINE_DECORATED, ActionId.INSERT_MULTI_MEASURE_REST, ActionId.INSERT_CLEF,
				ActionId.INSERT_DYNAMIC, ActionId.INSERT_KEY_SIGNATURE, ActionId.INSERT_TEMPO,
				ActionId.INSERT_TIME_SIGNATURE }) {
			Assert.assertTrue(insertId, registry.get(insertId) instanceof EditorAction);
		}
	}

	@Test
	public void testNewFileActionRegistration() {
		final ActionRegistry registry = new ActionRegistry();
		final boolean[] called = new boolean[1];
		final NewFileAction action = new NewFileAction(() -> called[0] = true);
		registry.register(action);

		Assert.assertEquals(action, registry.get(ActionId.FILE_NEW));
		action.actionPerformed(null);
		Assert.assertTrue(called[0]);
	}

	@Test
	public void testEditorActionLifecycle() {
		final ActionRegistry registry = new ActionRegistry();
		final boolean[] executed = new boolean[1];

		final EditorAction testEditorAction = new EditorAction("testEditorAction", "Test Editor Action") {
			@Override
			protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
				executed[0] = true;
			}
		};
		registry.register(testEditorAction);

		// Initially disabled since activeEditor is null
		Assert.assertFalse(testEditorAction.isEnabled());
		Assert.assertNull(testEditorAction.getEditor());

		// In headless unit test, verify setActiveEditor null keeps it disabled
		registry.setActiveEditor(null);
		Assert.assertFalse(testEditorAction.isEnabled());
	}

	@Test
	public void testInstallKeyBindings() {
		final ActionRegistry registry = new ActionRegistry();
		final BaseAction action = new BaseAction("customAction", "Custom Action") {
			@Override
			public void actionPerformed(final ActionEvent e) {
			}
		};
		action.withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK));
		action.withSecondaryKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_F12, 0));
		registry.register(action);

		final JPanel panel = new JPanel();
		final ComponentInputMap inputMap = new ComponentInputMap(panel);
		final ActionMap actionMap = new ActionMap();

		registry.installKeyBindings(inputMap, actionMap);

		Assert.assertEquals("customAction", inputMap.get(KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK)));
		Assert.assertEquals("customAction", inputMap.get(KeyStroke.getKeyStroke(KeyEvent.VK_F12, 0)));
		Assert.assertEquals(action, actionMap.get("customAction"));
	}

	@Test
	public void pageSetupActionUsesGFileMenuMnemonic() {
		final PageSetupAction action = new PageSetupAction();
		Assert.assertEquals(KeyEvent.VK_G, action.getValue(Action.MNEMONIC_KEY));
	}

	@Test
	public void testCursorMoveActionProperties() {
		final CursorMoveAction action = new CursorMoveAction(CursorMoveAction.Direction.LEFT_BAR);

		Assert.assertEquals(ActionId.CURSOR_LEFT_BAR, action.getId());
		Assert.assertEquals("Cursor Left Bar", action.getValue(Action.NAME));
		Assert.assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, InputEvent.CTRL_DOWN_MASK),
				action.getValue(Action.ACCELERATOR_KEY));
	}
}
