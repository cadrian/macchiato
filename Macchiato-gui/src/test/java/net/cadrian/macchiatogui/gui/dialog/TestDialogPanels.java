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

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.Action;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JRootPane;
import javax.swing.JToolBar;
import javax.swing.KeyStroke;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.gui.dialog.PlacementPanel.Option;
import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.print.PrintPreviewModel;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.BarStyle;
import net.cadrian.macchiatogui.nwc.model.Boundary;
import net.cadrian.macchiatogui.nwc.model.BoundaryStyle;
import net.cadrian.macchiatogui.nwc.model.Marker;
import net.cadrian.macchiatogui.nwc.model.Flow;
import net.cadrian.macchiatogui.nwc.model.FlowStyle;
import net.cadrian.macchiatogui.nwc.model.MarkerTarget;
import net.cadrian.macchiatogui.nwc.model.TextJustify;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.SustainPedal;
import net.cadrian.macchiatogui.nwc.model.Visibility;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

public class TestDialogPanels {

	@Test
	public void visibilityPanelLoadsAndAppliesVisibilityAndColor() {
		final VisibilityPanel panel = new VisibilityPanel();
		final SustainPedal pedal = new SustainPedal();

		panel.load(Visibility.TOP_STAFF, "3");
		panel.applyTo(pedal);
		Assert.assertEquals(Visibility.TOP_STAFF, pedal.getVisibility());
		Assert.assertEquals("3", pedal.getColor());

		panel.load(Visibility.NEVER, null);
		panel.applyTo(pedal);
		Assert.assertEquals(Visibility.NEVER, pedal.getVisibility());
		Assert.assertNull(pedal.getColor());

		panel.load(null, "1");
		Assert.assertEquals(Visibility.DEFAULT, panel.getVisibility());
		Assert.assertEquals("1", panel.getColor());
	}

	@Test
	public void placementPanelLoadsAndAppliesPositionAndWidth() {
		final PlacementPanel panel = new PlacementPanel(Option.STAFF_POSITION, Option.PRESERVE_WIDTH);
		final SustainPedal pedal = new SustainPedal();

		panel.load(9.5f, false);
		Assert.assertEquals(9.5f, panel.getStaffPosition(), 0f);
		Assert.assertFalse(panel.isPreserveWidth());

		panel.applyTo(pedal);
		Assert.assertEquals(9.5f, pedal.getPosition(0), 0f);
		Assert.assertFalse(pedal.isWide());

		panel.load(pedal);
		Assert.assertEquals(9.5f, panel.getStaffPosition(), 0f);
		Assert.assertFalse(panel.isPreserveWidth());
	}

	@Test
	public void placementPanelOnlyAppliesConfiguredFields() {
		final SustainPedal pedal = new SustainPedal();
		pedal.setPosition(0, 2.5f);
		pedal.setWide(true);

		final PlacementPanel panel = new PlacementPanel(Option.PRESERVE_WIDTH);
		panel.load(0f, false);
		panel.applyTo(pedal);

		Assert.assertEquals(2.5f, pedal.getPosition(0), 0f);
		Assert.assertFalse(pedal.isWide());
	}

	@Test
	public void previewSettingsPanelScalePresetsUpdateModel() {
		final PrintPreviewModel model = new PrintPreviewModel(new Score("test"), new ApplicationContext(), 0);
		final AtomicInteger changes = new AtomicInteger();
		final PrintPreviewSettingsPanel panel = new PrintPreviewSettingsPanel(model, changes::incrementAndGet);
		final JComboBox<?> preset = findScalePresetCombo(panel);
		Assert.assertNotNull(preset);
		preset.setSelectedItem("50");
		Assert.assertEquals(0.5, model.getPrintScale(), 0.0001);
		Assert.assertTrue(changes.get() > 0);
		model.setPrintScale(0.75);
		panel.load();
		Assert.assertEquals("75", preset.getSelectedItem());
		model.setPrintScale(0.63);
		panel.load();
		Assert.assertEquals("Custom", preset.getSelectedItem());
	}

	private static JComboBox<?> findScalePresetCombo(final java.awt.Container root) {
		for (final java.awt.Component component : root.getComponents()) {
			if (component instanceof final JComboBox<?> combo) {
				boolean hasCustom = false;
				boolean hasFifty = false;
				for (int i = 0; i < combo.getItemCount(); i++) {
					final Object item = combo.getItemAt(i);
					hasCustom |= "Custom".equals(item);
					hasFifty |= "50".equals(item);
				}
				if (hasCustom && hasFifty) {
					return combo;
				}
			} else if (component instanceof final java.awt.Container container) {
				final JComboBox<?> found = findScalePresetCombo(container);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	@Test
	public void barDialogPreservesAndDefaultsSysBreakAndExcludeFromBarCount() {
		final Bar existing = new Bar();
		existing.setStyle(BarStyle.DOUBLE);
		existing.setSysBreak(true);
		existing.setExcludeFromBarCount(true);
		existing.setVisibility(Visibility.TOP_STAFF);
		final BarDialog editDialog = new BarDialog(null, existing);
		try {
			final Bar edited = editDialog.getElement();
			Assert.assertEquals(BarStyle.DOUBLE, edited.getStyle());
			Assert.assertTrue(edited.isSysBreak());
			Assert.assertTrue(edited.isExcludeFromBarCount());
			Assert.assertEquals(Visibility.TOP_STAFF, edited.getVisibility());
		} finally {
			editDialog.dispose();
		}
		final BarDialog insertDialog = new BarDialog(null, null);
		try {
			final Bar inserted = insertDialog.getElement();
			Assert.assertEquals(BarStyle.SINGLE, inserted.getStyle());
			Assert.assertFalse(inserted.isSysBreak());
			Assert.assertFalse(inserted.isExcludeFromBarCount());
		} finally {
			insertDialog.dispose();
		}
	}

	@Test
	public void boundaryDialogPreservesAndDefaultsStyleFields() {
		final Boundary existing = new Boundary();
		existing.setStyle(BoundaryStyle.GAP);
		existing.setWidth(320);
		existing.setSystemConnections(true);
		existing.setVisibility(Visibility.ALWAYS);
		final BoundaryDialog editDialog = new BoundaryDialog(null, existing);
		try {
			final Boundary edited = editDialog.getElement();
			Assert.assertEquals(BoundaryStyle.GAP, edited.getStyle());
			Assert.assertEquals(320, edited.getWidth());
			Assert.assertTrue(edited.isSystemConnections());
			Assert.assertEquals(Visibility.ALWAYS, edited.getVisibility());
		} finally {
			editDialog.dispose();
		}
		final BoundaryDialog insertDialog = new BoundaryDialog(null, null);
		try {
			final Boundary inserted = insertDialog.getElement();
			Assert.assertEquals(BoundaryStyle.COLLAPSE, inserted.getStyle());
			Assert.assertEquals(200, inserted.getWidth());
			Assert.assertEquals(Visibility.DEFAULT, inserted.getVisibility());
		} finally {
			insertDialog.dispose();
		}
	}

	@Test
	public void markerDialogPreservesAndDefaultsTargets() {
		final Marker existing = new Marker();
		existing.setPosition(4.5f);
		existing.setTargets(List.of(MarkerTarget.ARTICULATION, MarkerTarget.SLUR));
		existing.setVisibility(Visibility.NEVER);
		final MarkerDialog editDialog = new MarkerDialog(null, existing);
		try {
			final Marker edited = editDialog.getElement();
			Assert.assertEquals(4.5f, edited.getPosition(), 0.001f);
			Assert.assertTrue(edited.isTarget(MarkerTarget.ARTICULATION));
			Assert.assertTrue(edited.isTarget(MarkerTarget.SLUR));
			Assert.assertFalse(edited.isTarget(MarkerTarget.TRIPLET));
			Assert.assertEquals(Visibility.NEVER, edited.getVisibility());
		} finally {
			editDialog.dispose();
		}
		final MarkerDialog insertDialog = new MarkerDialog(null, null);
		try {
			final Marker inserted = insertDialog.getElement();
			Assert.assertTrue(inserted.isTarget(MarkerTarget.ARTICULATION));
			Assert.assertEquals(0f, inserted.getPosition(), 0.001f);
			Assert.assertEquals(Visibility.DEFAULT, inserted.getVisibility());
		} finally {
			insertDialog.dispose();
		}
	}

	@Test
	public void flowDialogPreservesAndDefaultsFields() {
		final Flow existing = new Flow();
		existing.setStyle(FlowStyle.DS_AL_FINE);
		existing.setJustify(TextJustify.RIGHT);
		existing.setPosition(4.5f);
		existing.setVisibility(Visibility.NEVER);
		final FlowDialog editDialog = new FlowDialog(null, existing);
		try {
			final Flow edited = editDialog.getElement();
			Assert.assertEquals(FlowStyle.DS_AL_FINE, edited.getStyle());
			Assert.assertEquals(TextJustify.RIGHT, edited.getJustify());
			Assert.assertEquals(4.5f, edited.getPosition(), 0.001f);
			Assert.assertEquals(Visibility.NEVER, edited.getVisibility());
		} finally {
			editDialog.dispose();
		}
		final FlowDialog insertDialog = new FlowDialog(null, null);
		try {
			final Flow inserted = insertDialog.getElement();
			Assert.assertEquals(FlowStyle.SEGNO, inserted.getStyle());
			Assert.assertEquals(TextJustify.LEFT, inserted.getJustify());
			Assert.assertEquals(0f, inserted.getPosition(), 0.001f);
		} finally {
			insertDialog.dispose();
		}
	}

	@Test
	public void elementDialogUsesOkAsDefaultButton() {
		final ElementDialog dialog = new ElementDialog(null, "Test") {
			private static final long serialVersionUID = 1L;

			@Override
			protected boolean apply() {
				return true;
			}

			@Override
			public VisibleElement getElement() {
				return null;
			}
		};
		final JButton defaultButton = dialog.getRootPane().getDefaultButton();
		Assert.assertNotNull(defaultButton);
		Assert.assertEquals("OK", defaultButton.getText());
		dialog.dispose();
	}

	@Test
	public void buttonBarRightAlignsButtonsInToolbar() {
		final JButton okButton = new JButton("OK");
		final JButton cancelButton = new JButton("Cancel");
		final JToolBar toolbar = DialogSupport.createButtonBar(okButton, cancelButton);

		Assert.assertFalse(toolbar.isFloatable());
		Assert.assertEquals(3, toolbar.getComponentCount());
		Assert.assertTrue(toolbar.getComponent(0) instanceof Box.Filler);
		Assert.assertSame(okButton, toolbar.getComponent(1));
		Assert.assertSame(cancelButton, toolbar.getComponent(2));
	}

	@Test
	public void escapeBindingInvokesCancelAction() {
		final JRootPane rootPane = new JRootPane();
		final AtomicBoolean cancelled = new AtomicBoolean();
		DialogSupport.bindEscapeToCancel(rootPane, () -> cancelled.set(true));

		final KeyStroke escape = KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0);
		final Object actionKey = rootPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(escape);
		Assert.assertNotNull(actionKey);
		final Action action = rootPane.getActionMap().get(actionKey);
		Assert.assertNotNull(action);
		action.actionPerformed(new ActionEvent(rootPane, ActionEvent.ACTION_PERFORMED, "cancel"));
		Assert.assertTrue(cancelled.get());
	}

}
