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
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiato.interpreter.ClassConstructor;
import net.cadrian.macchiato.interpreter.ClassDefinition;
import net.cadrian.macchiato.interpreter.ClassField;
import net.cadrian.macchiato.interpreter.ClassMethod;
import net.cadrian.macchiato.interpreter.InterpreterException;
import net.cadrian.macchiato.interpreter.core.Context;
import net.cadrian.macchiato.interpreter.objects.MacObject;
import net.cadrian.macchiato.ruleset.ast.Def;
import net.cadrian.macchiato.ruleset.ast.Expression;
import net.cadrian.macchiato.ruleset.ast.Inheritance;
import net.cadrian.macchiato.ruleset.ast.Inheritance.Parent;
import net.cadrian.macchiato.ruleset.ast.Ruleset;
import net.cadrian.macchiato.ruleset.ast.Ruleset.ResolvedClass;
import net.cadrian.macchiato.ruleset.ast.expression.Identifier;

@SuppressWarnings("PMD.GodClass")
public class ClassDefinitionImpl implements ClassDefinition {

	private static final Logger LOGGER = LoggerFactory.getLogger(ClassDefinitionImpl.class);

	private final Ruleset ruleset;
	private final Identifier name;
	private final Expression invariant;
	private final Map<Identifier, MethodDefinition> methods = new LinkedHashMap<>();
	private final Map<Identifier, FieldDefinition> fields = new LinkedHashMap<>();
	private final ClassConstructor constructor;

	private final Set<ClassDefinitionImpl> parents = new LinkedHashSet<>();
	private final Set<ClassDefinition> conformanceCache = new LinkedHashSet<>();

	@FunctionalInterface
	public interface ClassRepository {
		ClassDefinition getClassDefinition(ResolvedClass resolvedClass);
	}

	private static class MethodDefinition {
		final ClassDefinition owner;
		final Identifier name;
		final ClassMethod method;
		final List<MethodDefinition> precursorMethods = new ArrayList<>();

		MethodDefinition(final ClassDefinition owner, final Identifier name, final ClassMethod method) {
			this.owner = owner;
			this.name = name;
			this.method = method;
		}

		void addPrecursorMethod(final MethodDefinition precursorMethod) {
			precursorMethods.add(precursorMethod);
		}

		@Override
		public String toString() {
			return "{MethodDefinition name=" + name + " method=" + method + "}";
		}
	}

	private static class FieldDefinition {
		@SuppressWarnings("unused")
		final ClassDefinition owner;
		final Identifier name;
		final ClassField field;

		FieldDefinition(final ClassDefinition owner, final Identifier name, final ClassField field) {
			this.owner = owner;
			this.name = name;
			this.field = field;
		}

		@Override
		public String toString() {
			return "{FieldDefinition name=" + name + " field=" + field + "}";
		}
	}

	public ClassDefinitionImpl(final ClassRepository repository, final ResolvedClass resolvedClass) {
		ruleset = resolvedClass.ruleset;
		name = resolvedClass.clazz.name();
		invariant = resolvedClass.clazz.getInvariant();

		final Map<Identifier, Map<ClassDefinition, MethodDefinition>> precursors = new LinkedHashMap<>();
		final Inheritance inheritance = resolvedClass.clazz.getInheritance();
		if (inheritance != null) {
			for (final Parent parent : inheritance.getParents()) {
				resolve(repository, parent, precursors);
			}
			LOGGER.debug("resolved precursors for {}: {}", name, precursors);
		}

		for (final Identifier field : resolvedClass.clazz.getFields()) {
			defineField(field);
		}

		ClassConstructor classConstructor = null;
		for (final Def def : resolvedClass.clazz.getDefs()) {
			final Identifier defName = def.name();
			if (defName.equals(name)) {
				classConstructor = new ClassConstructorImpl(this, def, defName, ruleset);
			} else {
				defineMethod(precursors, def, defName);
			}
		}
		for (final Map.Entry<Identifier, Map<ClassDefinition, MethodDefinition>> precursorsEntry : precursors
				.entrySet()) {
			getPrecursorMethod(precursorsEntry);
		}
		constructor = classConstructor == null ? new ClassDefaultConstructor(this, name, ruleset) : classConstructor;
	}

	private void defineField(final Identifier field) {
		final FieldDefinition newDefinition = new FieldDefinition(this, field,
				new ClassFieldImpl(this, field, ruleset));
		final FieldDefinition parentDefinition = fields.put(field, newDefinition);
		if (parentDefinition != null) {
			throw new InterpreterException("Field already exists: " + field.getName(), parentDefinition.name.position(),
					field.position());
		}
	}

	private void defineMethod(final Map<Identifier, Map<ClassDefinition, MethodDefinition>> precursors, final Def def,
			final Identifier defName) {
		final ClassMethodImpl method = new ClassMethodImpl(this, def, defName, ruleset);
		final MethodDefinition newDefinition = new MethodDefinition(this, defName, method);
		final Map<ClassDefinition, MethodDefinition> precursorDefinitions = precursors.remove(defName);
		if (precursorDefinitions != null) {
			for (final MethodDefinition precursorDefinition : precursorDefinitions.values()) {
				final Class<? extends MacObject>[] precursorArgTypes = precursorDefinition.method.getArgTypes();
				final Class<? extends MacObject>[] newArgTypes = method.getArgTypes();

				if (precursorArgTypes.length != newArgTypes.length) {
					throw new InterpreterException("Invalid redefinition: not the same number of arguments",
							precursorDefinition.name.position(), defName.position());
				}

				newDefinition.addPrecursorMethod(precursorDefinition);

				final MethodDefinition precursor = ((ClassDefinitionImpl) precursorDefinition.owner).methods
						.get(defName);
				method.addPrecursor((ClassMethodImpl) precursor.method);
			}
		}
		methods.put(defName, newDefinition);
	}

	private void getPrecursorMethod(
			final Map.Entry<Identifier, Map<ClassDefinition, MethodDefinition>> precursorsEntry) {
		final Identifier methodName = precursorsEntry.getKey();
		MethodDefinition concretePrecursorMethod = null;
		for (final MethodDefinition precursorMethod : precursorsEntry.getValue().values()) {
			LOGGER.debug("Checking method: {}", precursorMethod);
			if (precursorMethod.method.isConcrete()) {
				if (concretePrecursorMethod != null) {
					throw new InterpreterException(
							"Duplicate parent definition of " + methodName.getName() + " -- need redefine",
							precursorMethod.name.position(), concretePrecursorMethod.name.position());
				}
				concretePrecursorMethod = precursorMethod;
			}
		}
		if (concretePrecursorMethod != null) {
			methods.put(methodName, concretePrecursorMethod);
		} else {
			// not concrete, take whichever one, it's OK
			methods.put(methodName, precursorsEntry.getValue().values().iterator().next());
		}
	}

	private static String dottedName(final Identifier[] name, final int length) {
		final StringBuilder result = new StringBuilder();
		for (int i = 0; i < length; i++) {
			if (i > 0) {
				result.append('.');
			}
			result.append(name[i].getName());
		}
		return result.toString();
	}

	private void resolve(final ClassRepository repository, final Parent parent,
			final Map<Identifier, Map<ClassDefinition, MethodDefinition>> precursors) {
		final Identifier[] parentName = parent.getName();
		final int n = parentName.length - 1;
		Ruleset resolvedRuleset = ruleset;
		for (int i = 0; i < n; i++) {
			resolvedRuleset = resolvedRuleset.getRuleset(parentName[i]);
			if (resolvedRuleset == null) {
				throw new InterpreterException(
						"Class not found (unknown ruleset " + parentName[i].getName() + " in "
								+ dottedName(parentName, i) + "): " + dottedName(parentName, parentName.length),
						parent.position());
			}
		}
		final ResolvedClass resolvedClass = resolvedRuleset.resolveClass(parentName[n]);
		if (resolvedClass == null) {
			throw new InterpreterException("Class not found: " + dottedName(parentName, parentName.length),
					parent.position());
		}
		final ClassDefinitionImpl parentClassDefinition = (ClassDefinitionImpl) repository
				.getClassDefinition(resolvedClass);
		parents.add(parentClassDefinition);
		conformanceCache.add(parentClassDefinition);

		for (final FieldDefinition fieldDefinition : parentClassDefinition.fields.values()) {
			resolveParentField(fieldDefinition);
		}

		for (final MethodDefinition methodDefinition : parentClassDefinition.methods.values()) {
			resolveParentMethod(parent, precursors, parentClassDefinition, methodDefinition);
		}
	}

	private void resolveParentField(final FieldDefinition fieldDefinition) {
		final Identifier fieldName = fieldDefinition.name;
		final FieldDefinition otherDefinition = fields.put(fieldName, fieldDefinition);
		if (otherDefinition != null) {
			throw new InterpreterException("Field conflict: " + fieldName.getName(), otherDefinition.name.position(),
					fieldName.position());
		}
	}

	private void resolveParentMethod(final Parent parent,
			final Map<Identifier, Map<ClassDefinition, MethodDefinition>> precursors,
			final ClassDefinitionImpl parentClassDefinition, final MethodDefinition methodDefinition) {
		final Identifier methodName = methodDefinition.name;
		final Map<ClassDefinition, MethodDefinition> newPrecursorMethods = new LinkedHashMap<>();
		final Map<ClassDefinition, MethodDefinition> precursorMethods = precursors.putIfAbsent(methodName,
				newPrecursorMethods);
		if (precursorMethods == null) {
			newPrecursorMethods.put(parentClassDefinition, methodDefinition);
		} else {
			final MethodDefinition precursorDefinition = precursorMethods.values().iterator().next();
			final Class<? extends MacObject>[] precursorArgTypes = precursorDefinition.method.getArgTypes();
			final Class<? extends MacObject>[] methodArgTypes = methodDefinition.method.getArgTypes();

			if (precursorArgTypes.length != methodArgTypes.length) {
				throw new InterpreterException("Invalid redefinition: not the same number of arguments",
						precursorDefinition.name.position(), methodName.position(), parent.position());
			}

			precursorMethods.put(parentClassDefinition, methodDefinition);
		}
	}

	@Override
	public Identifier name() {
		return name;
	}

	@Override
	public Ruleset getRuleset() {
		return ruleset;
	}

	@Override
	public ClassConstructor getConstructor() {
		return constructor;
	}

	@Override
	public ClassField getField(final Ruleset ruleset, final Identifier name) {
		final FieldDefinition result = fields.get(name);
		return result == null ? null : result.field;
	}

	@Override
	public ClassMethod getMethod(final Ruleset ruleset, final Identifier name) {
		final MethodDefinition result = methods.get(name);
		return result == null ? null : result.method;
	}

	@Override
	public boolean conformsTo(final ClassDefinition classdef) {
		if (conformanceCache.contains(classdef)) {
			return true;
		}
		for (final ClassDefinition c : conformanceCache) {
			if (c.conformsTo(classdef)) {
				conformanceCache.add(classdef);
				return true;
			}
		}
		return false;
	}

	@Override
	public String toString() {
		return "{ClassDefinitionImpl name=" + name + " fields=" + fields + " methods=" + methods + "}";
	}

	void checkInvariant(final Context context) {
		context.checkContract(invariant, name.getName() + " invariant");
		for (final ClassDefinitionImpl parent : parents) {
			parent.checkInvariant(context);
		}
	}

}
