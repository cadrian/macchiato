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
package net.cadrian.macchiatogui.nwc.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * NWC custom object line ({@code |User|<Object-Type-Name>|...}). Plugin-defined
 * properties are kept in source order as raw nwctxt value text so unknown
 * fields survive import and persistence without a loaded script.
 */
public class UserObject extends VisibleElement {

	private String objectType = "";
	private UserObjectClass objectClass = UserObjectClass.STANDARD;
	private final Map<String, String> properties = new LinkedHashMap<>();

	public UserObject() {
	}

	public UserObject copy() {
		final UserObject result = new UserObject();
		result.copy(this);
		return result;
	}

	@Override
	public void accept(final VisitableElementVisitor visitor) {
		visitor.visitUserObject(this);
	}

	public String getObjectType() {
		return objectType;
	}

	public void setObjectType(final String objectType) {
		this.objectType = objectType == null ? "" : objectType;
	}

	public UserObjectClass getObjectClass() {
		return objectClass;
	}

	public void setObjectClass(final UserObjectClass objectClass) {
		this.objectClass = objectClass == null ? UserObjectClass.STANDARD : objectClass;
	}

	public Map<String, String> getProperties() {
		return Collections.unmodifiableMap(properties);
	}

	public String getProperty(final String key) {
		return properties.get(key);
	}

	public void setProperty(final String key, final String value) {
		if (key == null || key.isEmpty()) {
			throw new IllegalArgumentException("property key must not be empty");
		}
		if (value == null) {
			properties.remove(key);
		} else {
			properties.put(key, value);
		}
	}

	public void removeProperty(final String key) {
		properties.remove(key);
	}

	public float getPosition() {
		return getPosition(0);
	}

	public void setPosition(final float position) {
		setPosition(0, position);
	}

	@Override
	void copy(final VisibleElement element) {
		super.copy(element);
		if (element instanceof final UserObject user) {
			objectType = user.objectType;
			objectClass = user.objectClass;
			properties.clear();
			properties.putAll(user.properties);
		}
	}

	@Override
	public String toString() {
		return "UserObject [objectType=" + objectType + ", objectClass=" + objectClass + ", properties=" + properties
				+ ", position=" + getPosition() + ", " + super.toString() + "]";
	}

}
