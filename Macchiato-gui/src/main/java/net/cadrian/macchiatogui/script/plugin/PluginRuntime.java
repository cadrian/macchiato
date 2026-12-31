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
package net.cadrian.macchiatogui.script.plugin;

import java.awt.Graphics2D;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.editor.element.UserObjectElement;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.UserObject;
import net.cadrian.macchiatogui.script.LuaRuntime;
import net.cadrian.macchiatogui.script.host.ScriptHosts;

/**
 * Application-level plugin loader/dispatcher. One Lua session/state is kept per
 * plugin type per thread, honoring the single-thread ownership of LuaSession.
 */
public final class PluginRuntime {

	private static final Logger LOGGER = LoggerFactory.getLogger(PluginRuntime.class);
	public static final double WIDTH_ZOOM = 35.0;

	private final LuaRuntime luaRuntime;
	private final PluginCatalog catalog;
	private final ScriptHosts hosts;
	private final ThreadLocal<Map<String, PluginInstance>> instances = ThreadLocal
			.withInitial(LinkedHashMap::new);

	public PluginRuntime(final LuaRuntime luaRuntime, final PluginCatalog catalog) {
		this.luaRuntime = luaRuntime;
		this.catalog = catalog;
		hosts = ScriptHosts.standard();
	}

	public PluginCatalog getCatalog() {
		return catalog;
	}

	/** Human-readable staff-signature label for an object type: "PedalLine.fso" -> "PedalLine". */
	public static String signatureName(final String objectType) {
		if (objectType == null || objectType.isBlank()) {
			return "";
		}
		final int dot = objectType.lastIndexOf('.');
		return dot > 0 ? objectType.substring(0, dot) : objectType;
	}

	public boolean isNwcCompatible(final String objectType) {
		return catalog.isNwc275Compatible(objectType);
	}

	public boolean isActive(final String objectType) {
		if (objectType == null || objectType.isBlank() || !catalog.isEnabled(objectType)) {
			return false;
		}
		final PluginDescriptor descriptor = catalog.getDescriptor(objectType);
		return descriptor != null && descriptor.isAvailable();
	}

	public PluginInstance getInstance(final String objectType) {
		if (!isActive(objectType)) {
			return null;
		}
		final Map<String, PluginInstance> perThread = instances.get();
		PluginInstance instance = perThread.get(objectType);
		if (instance == null) {
			final PluginDescriptor descriptor = catalog.getDescriptor(objectType);
			instance = PluginInstance.load(this, descriptor, luaRuntime, hosts);
			perThread.put(objectType, instance);
		}
		return instance.isFailed() ? null : instance;
	}

	public List<PluginSpecField> getSpec(final UserObject object) {
		final PluginInstance instance = getInstance(object.getObjectType());
		return instance == null ? List.of() : instance.getSpec();
	}

	public void auditStaff(final Staff staff) {
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i) instanceof final UserObject user) {
				final PluginInstance instance = getInstance(user.getObjectType());
				if (instance != null) {
					instance.audit(user, staff, i);
				}
			}
		}
	}

	public void auditScore(final Score score) {
		for (int i = 0; i < score.getStaffCount(); i++) {
			auditStaff(score.getStaff(i));
		}
	}

	public boolean create(final UserObject object) {
		final PluginInstance instance = getInstance(object.getObjectType());
		return instance != null && instance.create(object);
	}

	public boolean spin(final UserObject object, final Staff staff, final int index, final int direction) {
		final PluginInstance instance = getInstance(object.getObjectType());
		return instance != null && instance.spin(object, staff, index, direction);
	}

	public List<PluginMenuItem> getMenuItems(final UserObject object, final Staff staff, final int index) {
		final PluginInstance instance = getInstance(object.getObjectType());
		return instance == null ? List.of() : instance.menuItems(object, staff, index);
	}

	public boolean menuClick(final UserObject object, final Staff staff, final int index, final int menuIndex,
			final int choice) {
		final PluginInstance instance = getInstance(object.getObjectType());
		return instance != null && instance.menuClick(object, staff, index, menuIndex, choice);
	}

	public boolean onChar(final UserObject object, final Staff staff, final int index, final int charCode) {
		final PluginInstance instance = getInstance(object.getObjectType());
		return instance != null && instance.onChar(object, staff, index, charCode);
	}

	public boolean transpose(final UserObject object, final Staff staff, final int index, final int semitones,
			final float notepos, final boolean updpatch) {
		final PluginInstance instance = getInstance(object.getObjectType());
		return instance != null && instance.transpose(object, staff, index, semitones, notepos, updpatch);
	}

	public Varargs span(final UserObject object, final Staff staff, final int index) {
		final PluginInstance instance = getInstance(object.getObjectType());
		return instance == null ? LuaValue.NIL : instance.span(object, staff, index);
	}

	/**
	 * Computes the plugin's preferred width in nwcdraw horizontal units
	 * (notehead widths). Returns NaN when no active plugin exists.
	 */
	public double computeWidth(final UserObject object, final StaffEditor staff, final String target) {
		final PluginInstance instance = getInstance(object.getObjectType());
		if (instance == null) {
			return Double.NaN;
		}
		return instance.width(object, staff, target);
	}

	public boolean lastEventTimedOut(final String objectType) {
		final PluginInstance instance = getInstance(objectType);
		return instance != null && instance.lastEventTimedOut();
	}

	public boolean draw(final UserObject object, final StaffEditor staff, final UserObjectElement element,
			final Graphics2D g2, final double x, final double y, final boolean viewerMode, final double zoom,
			final ScoreDrawContext sdc) {
		final PluginInstance instance = getInstance(object.getObjectType());
		if (instance == null) {
			return false;
		}
		return instance.draw(object, staff, element, g2, x, y, viewerMode, zoom, sdc);
	}

	public void play(final UserObject object, final Staff staff, final int index, final PluginPlaybackContext context) {
		final PluginInstance instance = getInstance(object.getObjectType());
		if (instance != null) {
			instance.play(object, staff, index, context);
		}
	}

	public void logError(final String message, final Throwable error) {
		LOGGER.warn(message, error);
	}

}
