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
package net.cadrian.macchiatogui.gui.editor.element;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Dynamic;
import net.cadrian.macchiatogui.nwc.model.DynamicStyle;

public class TestNonWideAnchor {

	@Test
	public void nonWideDynamicUsesAnchorWidthInEditModeOnly() {
		final Dynamic dynamic = new Dynamic();
		dynamic.setStyle(DynamicStyle.f);
		dynamic.setWide(false);

		final DynamicElement element = new DynamicElement(0, new ApplicationContext().getMusicFont(), dynamic);

		Assert.assertEquals(0.0, element.getPreferredWidth(true, 35.0), 0.001);
		Assert.assertEquals(5.0, element.getPreferredWidth(false, 35.0), 0.001);
	}

	@Test
	public void wideDynamicKeepsTextWidthInEditMode() {
		final Dynamic dynamic = new Dynamic();
		dynamic.setStyle(DynamicStyle.f);
		dynamic.setWide(true);

		final DynamicElement element = new DynamicElement(0, new ApplicationContext().getMusicFont(), dynamic);

		Assert.assertTrue(element.getPreferredWidth(false, 35.0) > 5.0);
	}

}
