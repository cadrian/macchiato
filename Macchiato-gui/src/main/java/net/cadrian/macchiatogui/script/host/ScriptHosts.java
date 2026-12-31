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
package net.cadrian.macchiatogui.script.host;

import java.awt.GraphicsEnvironment;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import net.cadrian.macchiatogui.nwc.model.NoteDuration;

/**
 * Bundle of environment-specific host services passed to a Lua session.
 */
public record ScriptHosts(DrawingHost drawing, NavigationHost navigation, ToolboxHost toolbox, PlaybackHost playback,
		UiHost ui, ClipHost clip) {

	public static ScriptHosts standard() {
		return new ScriptHosts(new DefaultDrawingHost(), new NavigationHost() {
		}, new ToolboxHost() {
			@Override
			public String genSigName(final String objectType) {
				if (objectType == null || objectType.isBlank()) {
					return "";
				}
				final int dot = objectType.lastIndexOf('.');
				return dot > 0 ? objectType.substring(0, dot) : objectType;
			}

			@Override
			public double drawStaffSigLabel(final String label) {
				return 0;
			}
		}, new PlaybackHost() {
			@Override
			public double getPpq() {
				return NoteDuration.Tick.QUARTER;
			}

			@Override
			public double getMaxSppOffset() {
				return NoteDuration.Tick.QUARTER * 30.0;
			}
		}, new UiHost() {
		}, new ClipHost() {
		});
	}

	private static final class DefaultDrawingHost implements DrawingHost {

		private volatile Set<String> typefaces;

		@Override
		public boolean hasTypeface(final String typeface) {
			if (typeface == null || typeface.isBlank()) {
				return false;
			}
			Set<String> names = typefaces;
			if (names == null) {
				final String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment()
						.getAvailableFontFamilyNames();
				names = new HashSet<>();
				for (final String name : available) {
					names.add(name.toLowerCase(Locale.ENGLISH));
				}
				typefaces = names;
			}
			return names.contains(typeface.toLowerCase(Locale.ENGLISH));
		}

	}

}
