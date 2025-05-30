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
 *
 */
package net.cadrian.macchiato.context;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

/**
 * Context class for Macchiato GUI. This class holds application-wide context
 * information.
 */
public class ApplicationContext {

	private static final MenuActions NO_MENU_ACTIONS = (MenuActions) Proxy.newProxyInstance(
			MenuActions.class.getClassLoader(), new Class<?>[] { MenuActions.class },
			(InvocationHandler) (proxy, method, args) -> {
				System.out.println("Called menu method: " + method.getName());
				return null;
			});

	private final Map<Float, MusicFont> musicFont = new HashMap<>();
	private MenuActions menuActions;

	public ApplicationContext() {
		menuActions = NO_MENU_ACTIONS;
	}

	public void onMenuAction(final MenuActions menuActions) {
		this.menuActions = menuActions != null ? menuActions : NO_MENU_ACTIONS;
	}

	public MenuActions getMenuActions() {
		return menuActions;
	}

	public void onKeyPressed(final int keyCode, final GuiActions actions) {
		switch (keyCode) {
		case 33: // Page up
			actions.previousStaff();
			break;
		case 34: // Page down
			actions.nextStaff();
			break;
		default:
			break;
		}
	}

	public MusicFont getMusicFont(final float size) {
		return musicFont.computeIfAbsent(size, s -> new MusicFont(s));
	}

}
