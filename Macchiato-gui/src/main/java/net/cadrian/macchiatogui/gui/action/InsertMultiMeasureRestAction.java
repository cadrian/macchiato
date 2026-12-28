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

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;

import javax.swing.KeyStroke;

import net.cadrian.macchiatogui.gui.editor.ScoreEditor;

public class InsertMultiMeasureRestAction extends EditorAction {

	private static final long serialVersionUID = 1L;

	public InsertMultiMeasureRestAction() {
		super(ActionId.INSERT_MULTI_MEASURE_REST, "Multi-Measure Rest");
		withMnemonic(KeyEvent.VK_M);
		withAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_M, 0));
	}

	@Override
	protected void actionPerformed(final ActionEvent e, final ScoreEditor editor) {
		editor.insertMultiRestBar();
	}

}
