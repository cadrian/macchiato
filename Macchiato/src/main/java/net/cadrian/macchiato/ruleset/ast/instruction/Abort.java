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
package net.cadrian.macchiato.ruleset.ast.instruction;

import net.cadrian.macchiato.common.parser.Position;
import net.cadrian.macchiato.ruleset.ast.Instruction;
import net.cadrian.macchiato.ruleset.ast.Node;

public class Abort implements Instruction {

	private final Position position;
	private final String message;

	@SuppressWarnings("PMD.ImplicitFunctionalInterface")
	public interface Visitor extends Node.Visitor {
		void visitAbort(Abort abort);
	}

	public Abort(final Position position, final String message) {
		this.position = position;
		this.message = message;
	}

	public String getMessage() {
		return message;
	}

	@Override
	public Position position() {
		return position;
	}

	@Override
	public void accept(final Node.Visitor v) {
		((Visitor) v).visitAbort(this);
	}

	@Override
	public Instruction simplify() {
		return this;
	}

	@Override
	public String toString() {
		return "{Abort: " + message + "}";
	}

}
