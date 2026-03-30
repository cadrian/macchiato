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

import net.cadrian.macchiato.common.parser.Position;
import net.cadrian.macchiato.interpreter.ClassConstructor;
import net.cadrian.macchiato.interpreter.ClassDefinition;
import net.cadrian.macchiato.interpreter.Identifiers;
import net.cadrian.macchiato.interpreter.InterpreterException;
import net.cadrian.macchiato.interpreter.core.Context;
import net.cadrian.macchiato.interpreter.objects.MacObject;
import net.cadrian.macchiato.ruleset.ast.Ruleset;
import net.cadrian.macchiato.ruleset.ast.expression.Identifier;

class ClassDefaultConstructor implements ClassConstructor {

	@SuppressWarnings("unchecked")
	private static final Class<? extends MacObject>[] ARG_TYPES = (Class<? extends MacObject>[]) new Class<?>[0];
	private static final Identifier[] ARG_NAMES = {};

	private final ClassDefinitionImpl classdef;
	private final Identifier name;
	private final Ruleset ruleset;

	ClassDefaultConstructor(final ClassDefinitionImpl classdef, final Identifier name, final Ruleset ruleset) {
		this.classdef = classdef;
		this.name = name;
		this.ruleset = ruleset;
	}

	@Override
	public Identifier name() {
		return name;
	}

	@Override
	public Class<? extends MacObject>[] getArgTypes() {
		return ARG_TYPES.clone();
	}

	@Override
	public Identifier[] getArgNames() {
		return ARG_NAMES.clone();
	}

	@Override
	public Class<? extends MacObject> getResultType() {
		return MacObject.class;
	}

	@Override
	public Ruleset getRuleset() {
		return ruleset;
	}

	@Override
	public ClassDefinition getTargetClassDefinition() {
		return classdef;
	}

	@Override
	public void run(final Context context, final Position position) {
		final MacClassObject target = new MacClassObject(classdef);
		final ClassDefinitionContext classdefContext = new ClassDefinitionContext(context, target, ruleset);
		try {
			classdef.checkInvariant(classdefContext);
		} catch (final InterpreterException e) {
			throw new InterpreterException(e.getMessage(), e, position);
		}
		context.set(Identifiers.RESULT, target);
	}

}
