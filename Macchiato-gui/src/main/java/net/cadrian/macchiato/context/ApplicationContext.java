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

import java.awt.event.InputEvent;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Context class for Macchiato GUI. This class holds application-wide context
 * information.
 */
public class ApplicationContext {

	private static final GuiActions NO_GUI_ACTIONS = (GuiActions) Proxy.newProxyInstance(
			GuiActions.class.getClassLoader(), new Class<?>[] { GuiActions.class },
			(InvocationHandler) (proxy, method, args) -> {
				System.out.println("Called menu method: " + method.getName());
				return null;
			});

	private final Map<Float, MusicFont> musicFont = new HashMap<>();
	private final AtomicReference<GuiActions> guiActions = new AtomicReference<>(NO_GUI_ACTIONS);

	public ApplicationContext() {
	}

	public GuiActions getGuiActions() {
		return guiActions.get();
	}

	public void setGuiActions(final GuiActions guiActions) {
		this.guiActions.set(guiActions != null ? guiActions : NO_GUI_ACTIONS);
	}

	public MusicFont getMusicFont(final float size) {
		return musicFont.computeIfAbsent(size, s -> new MusicFont(s));
	}

	public void onKeyPressed(final int keyCode, final int modifiersEx) {
		switch (keyCode) {
		case 33: // Page up
			if ((modifiersEx & InputEvent.SHIFT_DOWN_MASK) == 0) {
				guiActions.get().previousStaff();
			}
			break;
		case 34: // Page down
			if ((modifiersEx & InputEvent.SHIFT_DOWN_MASK) == 0) {
				guiActions.get().nextStaff();
			}
			break;
		default:
			System.out.println("Unhandled key pressed: " + keyCode);
		}
	}

}
