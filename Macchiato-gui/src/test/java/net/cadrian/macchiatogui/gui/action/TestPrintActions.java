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
package net.cadrian.macchiatogui.gui.action;

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.Action;
import javax.swing.KeyStroke;

import org.junit.Assert;
import org.junit.Test;

public class TestPrintActions {

	@Test
	public void printPreviewActionMetadata() {
		final PrintPreviewAction action = new PrintPreviewAction();
		Assert.assertEquals(ActionId.FILE_PRINT_PREVIEW, action.getId());
		Assert.assertEquals("Print Preview", action.getValue(Action.NAME));
		Assert.assertEquals(KeyEvent.VK_V, action.getValue(Action.MNEMONIC_KEY));
	}

	@Test
	public void printActionMetadata() {
		final PrintAction action = new PrintAction();
		Assert.assertEquals(ActionId.FILE_PRINT, action.getId());
		Assert.assertEquals("Print…", action.getValue(Action.NAME));
		Assert.assertEquals(KeyEvent.VK_P, action.getValue(Action.MNEMONIC_KEY));
		Assert.assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_P, InputEvent.CTRL_DOWN_MASK),
				action.getValue(Action.ACCELERATOR_KEY));
	}

	@Test
	public void exportPdfActionMetadata() {
		final ExportPdfAction action = new ExportPdfAction();
		Assert.assertEquals(ActionId.FILE_EXPORT_PDF, action.getId());
		Assert.assertEquals("Export PDF…", action.getValue(Action.NAME));
		Assert.assertEquals(KeyEvent.VK_E, action.getValue(Action.MNEMONIC_KEY));
	}
}
