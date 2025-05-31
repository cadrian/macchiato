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

public final class DoNothing implements Instruction {

	public static final DoNothing INSTANCE = new DoNothing();

	private DoNothing() {
		// singleton
	}

	@Override
	public Position position() {
		return Position.NONE;
	}

	@Override
	public Instruction simplify() {
		return this;
	}

	@Override
	public void accept(final Visitor v) {
		// do nothing :-)
	}

	@Override
	public String toString() {
		return "{DoNothing}";
	}

}
