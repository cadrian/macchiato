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
package net.cadrian.macchiatogui.gui.editor.element;

import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.NoteheadShape;
import net.cadrian.macchiatogui.nwc.model.StemDirection;

/**
 * Immutable description of one notehead item's rendering inputs. Use
 * {@link #builder()} at call sites to name each value instead of relying on a
 * long positional constructor.
 */
public record NoteHeadSpec(float notePosition, Duration noteDuration, AccidentalMark accidental,
		NoteHeadItem.StemPosition stemPosition, StemDirection stemDirection, GraceKind grace, String noteheadColor,
		NoteheadShape noteheadShape) {

	public static Builder builder() {
		return new Builder();
	}

	public static final class Builder {

		private float notePosition;
		private Duration noteDuration;
		private AccidentalMark accidental = AccidentalMark.none();
		private NoteHeadItem.StemPosition stemPosition;
		private StemDirection stemDirection;
		private GraceKind grace = GraceKind.NONE;
		private String noteheadColor;
		private NoteheadShape noteheadShape = NoteheadShape.STANDARD;

		private Builder() {
		}

		public Builder position(final float notePosition) {
			this.notePosition = notePosition;
			return this;
		}

		public Builder duration(final Duration noteDuration) {
			this.noteDuration = noteDuration;
			return this;
		}

		public Builder accidental(final AccidentalMark accidental) {
			this.accidental = accidental == null ? AccidentalMark.none() : accidental;
			return this;
		}

		public Builder stemPosition(final NoteHeadItem.StemPosition stemPosition) {
			this.stemPosition = stemPosition;
			return this;
		}

		public Builder stemDirection(final StemDirection stemDirection) {
			this.stemDirection = stemDirection;
			return this;
		}

		public Builder grace(final GraceKind grace) {
			this.grace = grace == null ? GraceKind.NONE : grace;
			return this;
		}

		public Builder noteheadColor(final String noteheadColor) {
			this.noteheadColor = noteheadColor;
			return this;
		}

		public Builder noteheadShape(final NoteheadShape noteheadShape) {
			this.noteheadShape = noteheadShape == null ? NoteheadShape.STANDARD : noteheadShape;
			return this;
		}

		public NoteHeadSpec build() {
			if (noteDuration == null) {
				throw new IllegalStateException("noteDuration is required");
			}
			return new NoteHeadSpec(notePosition, noteDuration, accidental, stemPosition, stemDirection, grace,
					noteheadColor, noteheadShape);
		}
	}

}
