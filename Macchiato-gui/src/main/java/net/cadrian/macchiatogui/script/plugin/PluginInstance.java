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
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.editor.element.UserObjectElement;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.UserObject;
import net.cadrian.macchiatogui.nwc.model.UserObjectClass;
import net.cadrian.macchiatogui.nwc.model.Visibility;
import net.cadrian.macchiatogui.nwc.parser.NwctxtValue;
import net.cadrian.macchiatogui.nwc.parser.NwctxtWriter;
import net.cadrian.macchiatogui.script.LuaRuntime;
import net.cadrian.macchiatogui.script.LuaScript;
import net.cadrian.macchiatogui.script.LuaScriptException;
import net.cadrian.macchiatogui.script.LuaSession;
import net.cadrian.macchiatogui.script.LuaTimeoutException;
import net.cadrian.macchiatogui.script.host.ScriptHosts;

final class PluginInstance {

	private static final Logger LOGGER = LoggerFactory.getLogger(PluginInstance.class);

	private final PluginRuntime runtime;
	private final PluginDescriptor descriptor;
	private final PluginEventBridge bridge;
	private final LuaSession session;
	private final LuaTable events;
	private final List<PluginSpecField> spec;
	private final Map<String, PluginSpecField> specById;
	private final boolean failed;
	private boolean lastEventTimedOut;

	private PluginInstance(final PluginRuntime runtime, final PluginDescriptor descriptor, final LuaRuntime luaRuntime,
			final ScriptHosts hosts) {
		this.runtime = runtime;
		this.descriptor = descriptor;
		bridge = new PluginEventBridge(runtime);
		session = luaRuntime.newSession(hosts, bridge);
		bridge.setInstance(this);
		bridge.setSession(session);
		session.setGlobal("userObjTypeName", LuaValue.valueOf(descriptor.getObjectType()));
		session.setGlobal("userObjSigName", LuaValue.valueOf(PluginRuntime.signatureName(descriptor.getObjectType())));
		LuaTable loaded = null;
		List<PluginSpecField> loadedSpec = new ArrayList<>();
		boolean loadFailed = false;
		try {
			final LuaScript script = luaRuntime.compileFile(descriptor.getScriptPath());
			final LuaValue result = session.execute(script, LuaValue.valueOf(descriptor.getObjectType()));
			if (!result.istable()) {
				throw new LuaScriptException("Plugin " + descriptor.getObjectType() + " did not return a table");
			}
			loaded = (LuaTable) result;
			loadedSpec = parseSpec(loaded.get("spec"));
		} catch (final IOException | RuntimeException e) {
			LOGGER.warn("Could not load plugin {}", descriptor.getObjectType(), e);
			loadFailed = true;
		}
		events = loaded;
		spec = List.copyOf(loadedSpec);
		specById = new LinkedHashMap<>();
		for (final PluginSpecField field : spec) {
			specById.put(field.id(), field);
		}
		failed = loadFailed;
	}

	static PluginInstance load(final PluginRuntime runtime, final PluginDescriptor descriptor,
			final LuaRuntime luaRuntime, final ScriptHosts hosts) {
		return new PluginInstance(runtime, descriptor, luaRuntime, hosts);
	}

	boolean isFailed() {
		return failed;
	}

	boolean lastEventTimedOut() {
		return lastEventTimedOut;
	}

	boolean isNwcCompatible() {
		return runtime.isNwcCompatible(descriptor.getObjectType());
	}

	List<PluginSpecField> getSpec() {
		return spec;
	}

	private static List<PluginSpecField> parseSpec(final LuaValue specValue) {
		final List<PluginSpecField> result = new ArrayList<>();
		if (!specValue.istable()) {
			return result;
		}
		final LuaTable table = specValue.checktable();
		for (int i = 1; i <= table.length(); i++) {
			final LuaValue entry = table.get(i);
			if (!entry.istable()) {
				continue;
			}
			final String id = entry.get("id").optjstring("");
			if (id.isBlank()) {
				continue;
			}
			final String type = entry.get("type").optjstring("text");
			final LuaValue defaultValue = entry.get("default");
			final double min = entry.get("min").optdouble(-1000.0);
			final double max = entry.get("max").optdouble(1000.0);
			final double step = entry.get("step").optdouble(1.0);
			final String label = entry.get("label").isstring() ? entry.get("label").tojstring() : null;
			final List<String> list = new ArrayList<>();
			final LuaValue listValue = entry.get("list");
			if (listValue.istable()) {
				final LuaTable listTable = listValue.checktable();
				for (int j = 1; j <= listTable.length(); j++) {
					list.add(listTable.get(j).tojstring());
				}
			}
			result.add(new PluginSpecField(id, type, defaultValue, min, max, step, list, label));
		}
		return result;
	}

	private LuaValue function(final String name) {
		final LuaValue value = events == null ? LuaValue.NIL : events.get(name);
		return value.isfunction() ? value : LuaValue.NIL;
	}

	boolean audit(final UserObject object, final Staff staff, final int index) {
		final LuaValue fn = function("audit");
		if (fn.isnil()) {
			return false;
		}
		bridge.beginModel(this, object, staff, index, "audit");
		return invokeModelEvent("audit", fn, object, staff, index);
	}

	boolean create(final UserObject object) {
		final LuaValue fn = function("create");
		final LuaTable t = buildTable(object);
		final Map<String, String> snapshot = snapshot(t);
		if (!fn.isnil()) {
			bridge.beginModel(this, object, null, -1, "create");
			invokeSafely("create", fn, t);
			if (bridge.isCancelled()) {
				return false;
			}
		}
		return syncTable(object, t, snapshot);
	}

	boolean spin(final UserObject object, final Staff staff, final int index, final int direction) {
		final LuaValue fn = function("spin");
		if (fn.isnil()) {
			return false;
		}
		bridge.beginModel(this, object, staff, index, "spin");
		final LuaTable t = buildTable(object);
		final Map<String, String> snapshot = snapshot(t);
		invokeSafely("spin", fn, t, LuaValue.valueOf(direction));
		return syncTable(object, t, snapshot);
	}

	private boolean invokeModelEvent(final String name, final LuaValue fn, final UserObject object,
			final Staff staff, final int index) {
		final LuaTable t = buildTable(object);
		final Map<String, String> snapshot = snapshot(t);
		invokeSafely(name, fn, t);
		return syncTable(object, t, snapshot);
	}

	double width(final UserObject object, final StaffEditor staff, final String target) {
		LuaValue fn = function("width");
		if (fn.isnil()) {
			fn = function("draw");
		}
		if (fn.isnil()) {
			return 0;
		}
		bridge.beginWidth(this, object, staff, target);
		final LuaTable t = buildTable(object);
		final Varargs result = invokeReturning("width", fn, t);
		if (result.narg() == 0 || !result.arg1().isnumber()) {
			return 0;
		}
		return result.arg1().todouble();
	}

	boolean draw(final UserObject object, final StaffEditor staff, final UserObjectElement element,
			final Graphics2D g2, final double x, final double y, final boolean viewerMode, final double zoom,
			final ScoreDrawContext sdc) {
		final LuaValue fn = function("draw");
		if (fn.isnil()) {
			return false;
		}
		bridge.beginDraw(this, object, staff, element, g2, x, y, viewerMode, zoom, sdc);
		final LuaTable t = buildTable(object);
		invokeSafely("draw", fn, t);
		return true;
	}

	void play(final UserObject object, final Staff staff, final int index, final PluginPlaybackContext context) {
		final LuaValue fn = function("play");
		if (fn.isnil()) {
			return;
		}
		bridge.beginPlay(this, object, staff, index, context);
		final LuaTable t = buildTable(object);
		invokeSafely("play", fn, t);
	}

	private void invokeSafely(final String event, final LuaValue fn, final LuaValue... args) {
		invokeReturning(event, fn, args);
	}

	private Varargs invokeReturning(final String event, final LuaValue fn, final LuaValue... args) {
		lastEventTimedOut = false;
		try {
			return session.invoke(fn, args);
		} catch (final LuaTimeoutException e) {
			lastEventTimedOut = true;
			LOGGER.warn("Plugin {} {} timed out", descriptor.getObjectType(), event);
			return LuaValue.NONE;
		} catch (final LuaScriptException | LuaError e) {
			LOGGER.warn("Plugin {} {} failed", descriptor.getObjectType(), event, e);
			return LuaValue.NONE;
		} catch (final RuntimeException e) {
			LOGGER.warn("Plugin {} {} failed", descriptor.getObjectType(), event, e);
			return LuaValue.NONE;
		}
	}

	private LuaTable buildTable(final UserObject object) {
		final LuaTable t = new LuaTable();
		t.set("Class", object.getObjectClass().getLabel());
		t.set("Pos", object.getPosition());
		t.set("Wide", LuaValue.valueOf(object.isWide()));
		if (object.getColor() != null) {
			t.set("Color", object.getColor());
		}
		final String visibility = visibilityLabel(object.getVisibility());
		if (visibility != null) {
			t.set("Visibility", visibility);
		}
		for (final Map.Entry<String, String> entry : object.getProperties().entrySet()) {
			final String key = entry.getKey();
			final PluginSpecField field = specById.get(key);
			if (field != null) {
				t.set(key, coerce(field, entry.getValue()));
			} else {
				t.set(key, decodeRaw(entry.getValue()));
			}
		}
		for (final PluginSpecField field : spec) {
			if (!t.get(field.id()).isnil() || field.defaultValue() == null || field.defaultValue().isnil()) {
				continue;
			}
			t.set(field.id(), coerce(field, null));
		}
		// Keep Macchiato's built-in Preserve Width (Wide) and every plugin boolean
		// Preserve Width field in sync, whichever side supplied the value.
		boolean preserveWidth = object.isWide();
		for (final PluginSpecField field : spec) {
			if (field.isPreserveWidth() && t.get(field.id()).optboolean(false)) {
				preserveWidth = true;
				break;
			}
		}
		if (preserveWidth) {
			t.set("Wide", LuaValue.TRUE);
			for (final PluginSpecField field : spec) {
				if (field.isPreserveWidth()) {
					t.set(field.id(), LuaValue.TRUE);
				}
			}
		}
		return t;
	}

	private Map<String, String> snapshot(final LuaTable t) {
		final Map<String, String> result = new LinkedHashMap<>();
		for (final LuaValue key : t.keys()) {
			if (!key.isstring()) {
				continue;
			}
			final String name = key.tojstring();
			result.put(name, snapshotValue(t.get(key)));
		}
		return result;
	}

	private static String snapshotValue(final LuaValue value) {
		if (value.isnil()) {
			return "nil";
		}
		if (value.isboolean()) {
			return "b:" + value.toboolean();
		}
		if (value.isnumber()) {
			return "n:" + value.todouble();
		}
		if (value.isstring()) {
			return "s:" + value.tojstring();
		}
		return "o:" + value.tojstring();
	}

	private boolean syncTable(final UserObject object, final LuaTable t, final Map<String, String> snapshot) {
		boolean changed = false;
		for (final LuaValue key : t.keys()) {
			if (!key.isstring()) {
				continue;
			}
			final String name = key.tojstring();
			final LuaValue value = t.get(name);
			if (snapshotValue(value).equals(snapshot.get(name))) {
				continue;
			}
			if ("Class".equals(name)) {
				final UserObjectClass cls = UserObjectClass.of(value.optjstring(""));
				if (cls != null) {
					object.setObjectClass(cls);
					changed = true;
				}
			} else if ("Pos".equals(name)) {
				object.setPosition((float) value.optdouble(object.getPosition()));
				changed = true;
			} else if ("Wide".equals(name)) {
				object.setWide(value.toboolean());
				changed = true;
			} else if ("Color".equals(name)) {
				object.setColor(value.isnil() ? null : value.tojstring());
				changed = true;
			} else if ("Visibility".equals(name)) {
				final Visibility v = visibilityOf(value.optjstring(""));
				if (v != null) {
					object.setVisibility(v);
					changed = true;
				}
			} else if (specById.containsKey(name)) {
				object.setProperty(name, encodeSpecValue(specById.get(name), value));
				changed = true;
			} else if (object.getProperties().containsKey(name)) {
				object.setProperty(name, encodeGeneric(value));
				changed = true;
			}
		}
		return changed;
	}

	private LuaValue coerce(final PluginSpecField field, final String raw) {
		if (raw == null) {
			if (field.defaultValue() == null || field.defaultValue().isnil()) {
				return LuaValue.NIL;
			}
			return normalizeDefault(field);
		}
		final String decoded = decodeScalar(raw);
		switch (field.type()) {
		case "bool":
			return LuaValue.valueOf(parseBool(decoded, field.defaultValue()));
		case "int":
			return LuaValue.valueOf((int) clamp(parseDouble(decoded, field.defaultValue()), field));
		case "float":
			return LuaValue.valueOf(clamp(parseDouble(decoded, field.defaultValue()), field));
		case "enum":
			if (field.list().isEmpty() || field.list().contains(decoded)) {
				return LuaValue.valueOf(decoded);
			}
			return normalizeDefault(field);
		default:
			return LuaValue.valueOf(decoded);
		}
	}

	private static LuaValue normalizeDefault(final PluginSpecField field) {
		final LuaValue def = field.defaultValue();
		if (def == null || def.isnil()) {
			return LuaValue.NIL;
		}
		return switch (field.type()) {
		case "bool" -> LuaValue.valueOf(def.optboolean(false));
		case "int" -> LuaValue.valueOf((int) clamp(def.optdouble(0), field));
		case "float" -> LuaValue.valueOf(clamp(def.optdouble(0), field));
		default -> LuaValue.valueOf(def.tojstring());
		};
	}

	private static double parseDouble(final String value, final LuaValue defaultValue) {
		try {
			return Double.parseDouble(value);
		} catch (final NumberFormatException e) {
			return defaultValue == null || defaultValue.isnil() ? 0 : defaultValue.optdouble(0);
		}
	}

	private static double clamp(final double value, final PluginSpecField field) {
		return Math.max(field.min(), Math.min(field.max(), value));
	}

	private static boolean parseBool(final String value, final LuaValue defaultValue) {
		if (value == null) {
			return defaultValue != null && defaultValue.optboolean(false);
		}
		return switch (value.trim().toLowerCase(Locale.ENGLISH)) {
		case "y", "yes", "true", "1" -> true;
		case "n", "no", "false", "0" -> false;
		default -> defaultValue != null && defaultValue.optboolean(false);
		};
	}

	private String encodeSpecValue(final PluginSpecField field, final LuaValue value) {
		if (value.isnil()) {
			return null;
		}
		return switch (field.type()) {
		case "bool" -> value.toboolean() ? "Y" : "N";
		case "int" -> Integer.toString(value.toint());
		case "float" -> numberText(value.todouble());
		case "enum" -> encodeEnum(value.tojstring());
		default -> NwctxtWriter.encodeString(value.tojstring());
		};
	}

	private static String encodeEnum(final String value) {
		if (value == null) {
			return null;
		}
		if (value.chars().allMatch(c -> Character.isLetterOrDigit(c) || c == '_' || c == '-' || c == '.')) {
			return value;
		}
		return NwctxtWriter.encodeString(value);
	}

	private static String encodeGeneric(final LuaValue value) {
		if (value.isnil()) {
			return null;
		}
		if (value.isboolean()) {
			return value.toboolean() ? "Y" : "N";
		}
		if (value.isnumber()) {
			return numberText(value.todouble());
		}
		return encodeEnum(value.tojstring());
	}

	private static String numberText(final double value) {
		if (value == Math.rint(value) && Math.abs(value) < 1e15) {
			return Long.toString((long) value);
		}
		return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
	}

	private static String decodeScalar(final String raw) {
		if (raw == null) {
			return null;
		}
		try {
			final NwctxtValue value = NwctxtValue.parse(raw);
			final String scalar = value.getScalarText();
			return scalar == null ? raw : scalar;
		} catch (final RuntimeException e) {
			return raw;
		}
	}

	private static LuaValue decodeRaw(final String raw) {
		final String decoded = decodeScalar(raw);
		if (decoded == null) {
			return LuaValue.NIL;
		}
		if (decoded.equalsIgnoreCase("Y") || decoded.equalsIgnoreCase("true")) {
			return LuaValue.TRUE;
		}
		if (decoded.equalsIgnoreCase("N") || decoded.equalsIgnoreCase("false")) {
			return LuaValue.FALSE;
		}
		try {
			return LuaValue.valueOf(Double.parseDouble(decoded));
		} catch (final NumberFormatException e) {
			return LuaValue.valueOf(decoded);
		}
	}

	private static String visibilityLabel(final Visibility visibility) {
		if (visibility == null) {
			return null;
		}
		return switch (visibility) {
		case DEFAULT -> "Default";
		case ALWAYS -> "Always";
		case TOP_STAFF -> "Top Staff Only";
		case SINGLE_STAFF_PRINTS -> "Single Staff Prints";
		case MULTI_STAFF_PRINTS -> "Multi Staff Prints";
		case NEVER -> "Never";
		};
	}

	private static Visibility visibilityOf(final String value) {
		if (value == null) {
			return null;
		}
		return switch (value.toLowerCase(Locale.ENGLISH)) {
		case "default" -> Visibility.DEFAULT;
		case "always" -> Visibility.ALWAYS;
		case "top staff only", "topstaff", "top_staff" -> Visibility.TOP_STAFF;
		case "single staff prints", "singlestaff" -> Visibility.SINGLE_STAFF_PRINTS;
		case "multi staff prints", "multistaff" -> Visibility.MULTI_STAFF_PRINTS;
		case "never" -> Visibility.NEVER;
		default -> Visibility.of(value);
		};
	}

	List<PluginMenuItem> menuItems(final UserObject object, final Staff staff, final int index) {
		final LuaValue menuFn = function("menuInit");
		final LuaValue menuValue = events == null ? LuaValue.NIL : events.get("menu");
		if (!menuValue.istable()) {
			return List.of();
		}
		if (!menuFn.isnil()) {
			bridge.beginModel(this, object, staff, index, "menuInit");
			invokeSafely("menuInit", menuFn, buildTable(object));
		}
		final LuaTable menu = menuValue.checktable();
		final List<PluginMenuItem> result = new ArrayList<>();
		for (int i = 1; i <= menu.length(); i++) {
			final LuaValue entry = menu.get(i);
			if (!entry.istable()) {
				continue;
			}
			final String type = entry.get("type").optjstring("command");
			final String name = entry.get("name").optjstring("");
			final boolean separator = entry.get("separator").optboolean(false);
			final boolean disable = entry.get("disable").optboolean(false);
			final boolean checkmark = entry.get("checkmark").optboolean(false);
			final String defaultValue = entry.get("default").isnil() ? null : entry.get("default").tojstring();
			final List<String> list = new ArrayList<>();
			final LuaValue listValue = entry.get("list");
			if (listValue.istable()) {
				final LuaTable listTable = listValue.checktable();
				for (int k = 1; k <= listTable.length(); k++) {
					list.add(listTable.get(k).tojstring());
				}
			}
			result.add(new PluginMenuItem(i, type, name, separator, disable, checkmark, defaultValue, list));
		}
		return result;
	}

	boolean menuClick(final UserObject object, final Staff staff, final int index, final int menuIndex,
			final int choice) {
		final LuaValue fn = function("menuClick");
		if (fn.isnil()) {
			return false;
		}
		bridge.beginModel(this, object, staff, index, "menuClick");
		final LuaTable t = buildTable(object);
		final Map<String, String> snapshot = snapshot(t);
		final LuaValue choiceValue = choice > 0 ? LuaValue.valueOf(choice) : LuaValue.NIL;
		invokeSafely("menuClick", fn, t, LuaValue.valueOf(menuIndex), choiceValue);
		if (bridge.isCancelled()) {
			return false;
		}
		return syncTable(object, t, snapshot);
	}

	boolean onChar(final UserObject object, final Staff staff, final int index, final int charCode) {
		final LuaValue fn = function("onChar");
		if (fn.isnil()) {
			return false;
		}
		bridge.beginModel(this, object, staff, index, "onChar");
		final LuaTable t = buildTable(object);
		final Map<String, String> snapshot = snapshot(t);
		final Varargs result = invokeReturning("onChar", fn, t, LuaValue.valueOf(charCode));
		if (result.arg1().toboolean()) {
			syncTable(object, t, snapshot);
			return true;
		}
		return false;
	}

	boolean transpose(final UserObject object, final Staff staff, final int index, final int semitones,
			final float notepos, final boolean updpatch) {
		final LuaValue fn = function("transpose");
		if (fn.isnil()) {
			return false;
		}
		bridge.beginModel(this, object, staff, index, "transpose");
		final LuaTable t = buildTable(object);
		final Map<String, String> snapshot = snapshot(t);
		invokeSafely("transpose", fn, t, LuaValue.valueOf(semitones), LuaValue.valueOf(notepos),
				LuaValue.valueOf(updpatch));
		return syncTable(object, t, snapshot);
	}

	Varargs span(final UserObject object, final Staff staff, final int index) {
		final LuaValue fn = function("span");
		if (fn.isnil()) {
			return LuaValue.NIL;
		}
		bridge.beginModel(this, object, staff, index, "span");
		return invokeReturning("span", fn, buildTable(object));
	}

	PluginDescriptor getDescriptor() {
		return descriptor;
	}

	LuaSession getSession() {
		return session;
	}

	PluginEventBridge getBridge() {
		return bridge;
	}

}
