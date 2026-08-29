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
package net.cadrian.macchiatogui.gui.options;

import java.util.ArrayList;
import java.util.List;

import javax.swing.JPanel;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.context.ApplicationOptions;

abstract class AbstractOptionsPanel extends JPanel {

	private static final long serialVersionUID = 7268499614109884670L;

	@FunctionalInterface
	static interface OptionSaver {
		void save(ApplicationOptions options);
	}

	protected final ApplicationContext context;

	private final List<OptionSaver> optionSavers = new ArrayList<>();

	protected AbstractOptionsPanel(final ApplicationContext context) {
		this.context = context;
	}

	void load() {
		final ApplicationOptions options = context.getOptions();
		loadOptions(options);
	}

	protected abstract void loadOptions(ApplicationOptions options);

	void save() {
		final ApplicationOptions options = context.getOptions();
		for (final OptionSaver saver : optionSavers) {
			saver.save(options);
		}
		optionSavers.clear();
	}

	void cancel() {
		optionSavers.clear();
	}

	protected void addOptionSaver(final OptionSaver saver) {
		optionSavers.add(saver);
	}

}
