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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.cadrian.macchiato.common.parser.Position;
import net.cadrian.macchiato.interpreter.ClassDefinition;
import net.cadrian.macchiato.interpreter.ClassMethod;
import net.cadrian.macchiato.interpreter.ContractException;
import net.cadrian.macchiato.interpreter.InterpreterException;
import net.cadrian.macchiato.interpreter.core.Context;
import net.cadrian.macchiato.interpreter.objects.MacObject;
import net.cadrian.macchiato.ruleset.ast.Def;
import net.cadrian.macchiato.ruleset.ast.FormalArgs;
import net.cadrian.macchiato.ruleset.ast.Instruction;
import net.cadrian.macchiato.ruleset.ast.Ruleset;
import net.cadrian.macchiato.ruleset.ast.expression.Identifier;

class ClassMethodImpl implements ClassMethod {

	private final ClassDefinitionImpl classdef;
	private final Def def;
	private final Identifier name;
	private final Ruleset ruleset;
	private final Class<? extends MacObject>[] argTypes;
	private final Identifier[] argNames;
	private final List<ClassMethodImpl> precursors = new ArrayList<>();

	@SuppressWarnings("unchecked")
	ClassMethodImpl(final ClassDefinitionImpl classdef, final Def def, final Identifier name, final Ruleset ruleset) {
		this.classdef = classdef;
		this.def = def;
		this.name = name;
		this.ruleset = ruleset;

		final FormalArgs args = def.getArgs();
		argTypes = new Class[args.size()];
		Arrays.fill(argTypes, MacObject.class);
		argNames = args.toArray();
	}

	void addPrecursor(final ClassMethodImpl precursor) {
		precursors.add(precursor);
	}

	@Override
	public Identifier name() {
		return name;
	}

	@Override
	public Class<? extends MacObject>[] getArgTypes() {
		return argTypes.clone();
	}

	@Override
	public Identifier[] getArgNames() {
		return argNames.clone();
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
	public Class<MacClassObject> getTargetType() {
		return MacClassObject.class;
	}

	@Override
	public ClassDefinition getTargetClassDefinition() {
		return classdef;
	}

	@Override
	public boolean isConcrete() {
		return def.getInstruction() != null;
	}

	@Override
	public void run(final MacClassObject target, final Context context, final Position position) {
		final ClassDefinitionContext classdefContext;
		if (context instanceof ClassDefinitionContext
				&& ((ClassDefinitionContext) context).getTarget().equals(target)) {
			classdefContext = (ClassDefinitionContext) context;
		} else {
			classdefContext = new ClassDefinitionContext(context, target, ruleset);
		}
		final Instruction instruction = def.getInstruction();
		if (instruction == null) {
			throw new InterpreterException("Def is not concrete", def.position());
		}
		try {
			evaluateOldData(classdefContext);
			classdef.checkInvariant(classdefContext);
			checkRequires(classdefContext);
			classdefContext.eval(instruction);
			checkEnsures(classdefContext);
			classdef.checkInvariant(classdefContext);
		} catch (final InterpreterException e) {
			throw new InterpreterException(e.getMessage(), e, position);
		}
	}

	@SuppressWarnings("PMD.CyclomaticComplexity")
	private boolean checkRequires(final Context context) {
		boolean ok = false;
		final List<ContractException> fails = new ArrayList<>();
		try {
			if (context.checkContract(def.getRequires(), "Requires")) {
				ok = true;
			}
		} catch (final ContractException e) {
			fails.add(e);
		}
		for (final ClassMethodImpl precursor : precursors) {
			try {
				if (precursor.checkRequires(context)) {
					ok = true;
				}
			} catch (final ContractException e) {
				fails.add(e);
			}
		}
		if (!ok && !fails.isEmpty()) {
			final List<Position> positions = new ArrayList<>(fails.size());
			final StringBuilder msg = new StringBuilder("Requires failed:");
			for (final ContractException fail : fails) {
				msg.append('\n').append(fail.getMessage());
				positions.addAll(Arrays.asList(fail.getPosition()));
			}
			throw new ContractException(msg.toString(), positions.toArray(new Position[0]));
		}
		return ok;
	}

	private void evaluateOldData(final Context context) {
		context.evaluateOldData(def.getEnsures());
		for (final ClassMethodImpl precursor : precursors) {
			precursor.evaluateOldData(context);
		}
	}

	private void checkEnsures(final Context context) {
		context.checkContract(def.getEnsures(), "Ensures");
		for (final ClassMethodImpl precursor : precursors) {
			precursor.checkEnsures(context);
		}
	}

	@Override
	public String toString() {
		return "{ClassMethodImpl name=" + name + " def=" + def + "}";
	}

}
