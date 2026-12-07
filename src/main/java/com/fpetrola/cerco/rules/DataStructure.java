package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.project.ImportTable;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Whether a type of a file is a data structure: one of its direct supertypes is a collection, a map, an iterator or a
 * character sequence of the JDK, and the file says so, by importing it by name or writing its full name. A name the
 * file leaves bare (an on-demand import, or java.lang's own) could be a type of the project by that name, which a
 * rule of one file cannot tell: it is not let go.
 */
final class DataStructure {
  private static final Set<String> JDK = Set.of("java.util.Iterator", "java.util.Collection", "java.util.List",
      "java.util.Set", "java.util.Queue", "java.util.Deque", "java.util.Map", "java.util.AbstractList",
      "java.util.AbstractCollection", "java.util.RandomAccess", "java.lang.Iterable", "java.lang.CharSequence");
  private final ImportTable imports;

  DataStructure(CompilationUnit unit) {
    this.imports = new ImportTable(unit);
  }

  /** Whether a class, interface, enum or record extends or implements a structure of the JDK. */
  boolean is(TypeDeclaration<?> type) {
    Stream<ClassOrInterfaceType> above = Stream.of(
        type.toClassOrInterfaceDeclaration().stream().flatMap(declaration -> Stream.concat(
            declaration.getExtendedTypes().stream(), declaration.getImplementedTypes().stream())),
        type.toEnumDeclaration().stream().map(EnumDeclaration::getImplementedTypes).flatMap(Collection::stream),
        type.toRecordDeclaration().stream().map(RecordDeclaration::getImplementedTypes).flatMap(Collection::stream))
        .flatMap(supertypes -> supertypes);
    return above.anyMatch(supertype -> imports.name(supertype).qualified().filter(JDK::contains).isPresent());
  }
}
