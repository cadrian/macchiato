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

public class ShowFileHistoryAction extends BaseAction {

	private static final long serialVersionUID = 1L;

	private final Runnable onShowHistory;

	public ShowFileHistoryAction(final Runnable onShowHistory) {
		super(ActionId.FILE_HISTORY, "History…");
		this.onShowHistory = onShowHistory;
		withMnemonic(KeyEvent.VK_H);
	}

	@Override
	public void actionPerformed(final ActionEvent e) {
		if (onShowHistory != null) {
			onShowHistory.run();
		}
	}

}
