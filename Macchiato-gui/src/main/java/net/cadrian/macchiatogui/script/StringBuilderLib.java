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
package net.cadrian.macchiatogui.script;

import java.util.function.Function;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.VarArgFunction;

/**
 * Host-side NWC {@code StringBuilder} helper object.
 */
final class StringBuilderLib {

	private final Globals globals;
	private final LuaTable methods = new LuaTable();
	private final LuaTable metatable = new LuaTable();

	private StringBuilderLib(final Globals globals) {
		this.globals = globals;
		methods.set("add", fn(this::add));
		methods.set("prepend", fn(this::prepend));
		methods.set("reset", fn(this::reset));
		methods.set("__tostring", fn(this::toStringValue));
		metatable.set("__index", methods);
		metatable.set("__tostring", methods.get("__tostring"));
	}

	static void install(final Globals globals, final LuaTable rootTable) {
		final StringBuilderLib lib = new StringBuilderLib(globals);
		final LuaTable clazz = new LuaTable();
		clazz.set("ID", "StringBuilder");
		clazz.set("new", fn(args -> lib.create(args)));
		clazz.set("Writer", fn(lib::writer));
		rootTable.set("StringBuilder", clazz);
	}

	private LuaValue create(final Varargs args) {
		final LuaTable instance = new LuaTable();
		instance.setmetatable(metatable);
		final LuaTable parts = new LuaTable();
		instance.set("parts", parts);
		int index = 1;
		for (int i = 1; i <= args.narg(); i++) {
			parts.set(index++, args.arg(i).tojstring());
		}
		return instance;
	}

	private Varargs add(final Varargs args) {
		final LuaTable self = args.arg1().checktable();
		final LuaTable parts = self.get("parts").checktable();
		int index = parts.length() + 1;
		for (int i = 2; i <= args.narg(); i++) {
			parts.set(index++, args.arg(i).tojstring());
		}
		return self;
	}

	private Varargs prepend(final Varargs args) {
		final LuaTable self = args.arg1().checktable();
		final LuaTable old = self.get("parts").checktable();
		final LuaTable parts = new LuaTable();
		int index = 1;
		for (int i = 2; i <= args.narg(); i++) {
			parts.set(index++, args.arg(i).tojstring());
		}
		for (int i = 1; i <= old.length(); i++) {
			parts.set(index++, old.get(i).tojstring());
		}
		self.set("parts", parts);
		return self;
	}

	private Varargs reset(final Varargs args) {
		final LuaTable self = args.arg1().checktable();
		self.set("parts", new LuaTable());
		return self;
	}

	private Varargs toStringValue(final Varargs args) {
		final LuaTable self = args.arg1().checktable();
		final LuaTable parts = self.get("parts").checktable();
		final StringBuilder result = new StringBuilder();
		for (int i = 1; i <= parts.length(); i++) {
			result.append(parts.get(i).tojstring());
		}
		return LuaValue.valueOf(result.toString());
	}

	private Varargs writer(final Varargs args) {
		final LuaValue value = args.arg1();
		if (value.isnil()) {
			return LuaValue.valueOf("");
		}
		if (value.istable()) {
			final LuaValue writeUsing = value.get("WriteUsing");
			if (writeUsing.isfunction()) {
				final LuaTable out = new LuaTable();
				int[] next = { 1 };
				final LuaValue writer = new VarArgFunction() {
					@Override
					public Varargs invoke(final Varargs a) {
						for (int i = 1; i <= a.narg(); i++) {
							out.set(next[0]++, a.arg(i).tojstring());
						}
						return NIL;
					}
				};
				writeUsing.call(value, writer);
				final StringBuilder sb = new StringBuilder();
				for (int i = 1; i < next[0]; i++) {
					sb.append(out.get(i).tojstring());
				}
				return LuaValue.valueOf(sb.toString());
			}
		}
		final LuaValue tostring = globals.get("tostring");
		if (!tostring.isnil()) {
			return LuaValue.valueOf(tostring.call(value).tojstring());
		}
		return LuaValue.valueOf(value.tojstring());
	}

	private static LuaValue fn(final Function<Varargs, Varargs> function) {
		return new VarArgFunction() {
			@Override
			public Varargs invoke(final Varargs args) {
				try {
					return function.apply(args);
				} catch (final LuaError e) {
					throw e;
				}
			}
		};
	}

}
