package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.project.ImportTable;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Whether a type of a file is a data structure: one of its direct supertypes is a collection, a map, an iterator or a
 * character sequence of the JDK, as the file names it. A type of the file's own by one of those names is not one.
 */
final class DataStructure {
  private static final Set<String> UTIL = Set.of("Iterator", "Collection", "List", "Set", "Queue", "Deque", "Map",
      "AbstractList", "AbstractCollection", "RandomAccess");
  private static final Set<String> LANG = Set.of("Iterable", "CharSequence");
  private final ImportTable imports;
  private final Set<String> declared;
  private final boolean utilOnDemand;

  DataStructure(CompilationUnit unit) {
    this.imports = new ImportTable(unit);
    this.declared = unit.findAll(TypeDeclaration.class).stream().map(TypeDeclaration::getNameAsString)
        .collect(Collectors.toSet());
    this.utilOnDemand = unit.getImports().stream()
        .anyMatch(one -> one.isAsterisk() && !one.isStatic() && one.getNameAsString().equals("java.util"));
  }

  boolean is(TypeDeclaration<?> type) {
    return type.toClassOrInterfaceDeclaration().stream()
        .flatMap(declaration -> Stream.concat(declaration.getExtendedTypes().stream(),
            declaration.getImplementedTypes().stream()))
        .anyMatch(this::ofTheJdk);
  }

  private boolean ofTheJdk(ClassOrInterfaceType supertype) {
    String simple = supertype.getNameAsString();
    String full = imports.name(supertype).qualified().orElse(bare(simple));
    return full.equals("java.util." + simple) && UTIL.contains(simple)
        || full.equals("java.lang." + simple) && LANG.contains(simple);
  }

  /** Where a bare name goes: the file's own type first, then java.util when imported whole, then java.lang. */
  private String bare(String simple) {
    String home = utilOnDemand && UTIL.contains(simple) ? "java.util." : "java.lang.";
    return declared.contains(simple) ? simple : home + simple;
  }
}
