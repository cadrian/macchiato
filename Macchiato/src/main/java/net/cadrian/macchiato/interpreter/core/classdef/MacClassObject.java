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
package net.cadrian.macchiato.interpreter.core.classdef;

import java.util.LinkedHashMap;
import java.util.Map;

import net.cadrian.macchiato.interpreter.ClassDefinition;
import net.cadrian.macchiato.interpreter.Field;
import net.cadrian.macchiato.interpreter.Method;
import net.cadrian.macchiato.interpreter.objects.MacObject;
import net.cadrian.macchiato.ruleset.ast.Ruleset;
import net.cadrian.macchiato.ruleset.ast.expression.Identifier;

public class MacClassObject implements MacObject {

	private final ClassDefinition classdef;
	private final Map<String, MacObject> fieldValues = new LinkedHashMap<>();

	public MacClassObject(final ClassDefinition classdef) {
		this.classdef = classdef;
	}

	@SuppressWarnings("unchecked")
	@Override
	public <T extends MacObject, R extends MacObject> Field<T, R> getField(final Ruleset ruleset,
			final Identifier name) {
		return (Field<T, R>) classdef.getField(ruleset, name);
	}

	@SuppressWarnings("unchecked")
	@Override
	public <T extends MacObject> Method<T> getMethod(final Ruleset ruleset, final Identifier name) {
		return (Method<T>) classdef.getMethod(ruleset, name);
	}

	@Override
	public <T extends MacObject> T asIndexType(final Class<T> type) {
		if (type == getClass()) {
			return type.cast(this);
		}
		return null;
	}

	MacObject getFieldValue(final String name) {
		return fieldValues.get(name);
	}

	MacObject setFieldValue(final String name, final MacObject newValue) {
		return fieldValues.put(name, newValue);
	}

}
