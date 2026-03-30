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

import net.cadrian.macchiato.interpreter.ClassMethod;
import net.cadrian.macchiato.interpreter.Field;
import net.cadrian.macchiato.interpreter.Function;
import net.cadrian.macchiato.interpreter.ObjectInexistentException;
import net.cadrian.macchiato.interpreter.core.Context;
import net.cadrian.macchiato.interpreter.core.LocalContext;
import net.cadrian.macchiato.interpreter.objects.MacObject;
import net.cadrian.macchiato.ruleset.ast.Ruleset;
import net.cadrian.macchiato.ruleset.ast.expression.Identifier;

class ClassDefinitionContext extends LocalContext {

	private final MacClassObject target;

	ClassDefinitionContext(final Context parent, final MacClassObject target, final Ruleset ruleset) {
		super(parent, ruleset);
		if (target == null) {
			throw new ObjectInexistentException("BUG: Method target does not exist");
		}
		this.target = target;
	}

	public MacClassObject getTarget() {
		return target;
	}

	@Override
	protected <T extends MacObject> T getDefault(final Identifier key) {
		final Field<MacClassObject, T> field = target.getField(ruleset, key);
		if (field != null) {
			return field.get(getTarget(), this, key.position());
		}
		return super.getDefault(key);
	}

	@Override
	protected <T extends MacObject> T setDefault(final Identifier key, final T value) {
		final Field<MacClassObject, T> field = target.getField(ruleset, key);
		if (field != null) {
			return field.set(getTarget(), this, key.position(), value);
		}
		return super.setDefault(key, value);
	}

	@Override
	protected Function getUncachedFunction(final Identifier name) {
		final ClassMethod method = (ClassMethod) target.<MacClassObject>getMethod(ruleset, name);
		if (method != null) {
			return new MethodFunction(method);
		}
		return super.getUncachedFunction(name);
	}

	@Override
	public LocalContext newLocalContext(final Ruleset ruleset) {
		return new ClassDefinitionContext(this, target, ruleset);
	}

}
