package com.fpetrola.cerco.measure;

import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * How a non-private static method may stand as an entrance to its type: by its name (main, or a factory prefix) or
 * by its shape (it answers its own type, bare, qualified by the types it sits in, or in an Optional). One
 * definition for no-static-method and for the survey's mirror.
 */
public final class StaticEntrance {
  private static final String MAIN = "main";
  private static final String OPTIONAL = "Optional";
  private final List<String> prefixes;

  public StaticEntrance(List<String> prefixes) {
    this.prefixes = List.copyOf(prefixes);
  }

  /** Whether the method may stand, by name or by shape. */
  public boolean allowed(MethodDeclaration method) {
    return method.getNameAsString().equals(MAIN) || prefixed(method) || byShape(method);
  }

  /** Whether it stands only by the prefix of its name: allowed, though it does not answer its own type. */
  public boolean byPrefixOnly(MethodDeclaration method) {
    return method.isStatic() && !method.isPrivate() && prefixed(method) && !byShape(method);
  }

  private boolean prefixed(MethodDeclaration method) {
    String name = method.getNameAsString();
    return prefixes.stream().anyMatch(prefix -> name.equals(prefix)
        || (name.startsWith(prefix) && Character.isUpperCase(name.charAt(prefix.length()))));
  }

  /**
   * It answers its own type: bare, or written with the types it sits in ({@code Outer.Own}), or in an Optional. A
   * qualifier that is not one of the enclosing types (another's {@code Map.Entry}, a package) is another type.
   */
  private boolean byShape(MethodDeclaration method) {
    List<String> enclosing = enclosing(method);
    return method.getType().toClassOrInterfaceType().map(this::unwrapped).map(this::written)
        .filter(written -> !written.isEmpty() && written.size() <= enclosing.size()
            && enclosing.subList(0, written.size()).equals(written))
        .isPresent();
  }

  /** A type's name, innermost first: {@code Outer.Own} is [Own, Outer]. */
  private List<String> written(ClassOrInterfaceType type) {
    return Stream.iterate(Optional.of(type), Optional::isPresent, at -> at.flatMap(ClassOrInterfaceType::getScope))
        .flatMap(Optional::stream).map(ClassOrInterfaceType::getNameAsString).toList();
  }

  /** The types a method sits in, innermost first. */
  private List<String> enclosing(MethodDeclaration method) {
    List<String> names = new ArrayList<>(method.findCompilationUnit().stream()
        .flatMap(unit -> unit.findAll(TypeDeclaration.class, type -> type.isAncestorOf(method)).stream())
        .map(TypeDeclaration::getNameAsString).toList());
    Collections.reverse(names);
    return names;
  }

  /** The type an Optional holds; any other type as it is. */
  private ClassOrInterfaceType unwrapped(ClassOrInterfaceType type) {
    return type.getTypeArguments().filter(arguments -> type.getNameAsString().equals(OPTIONAL)
        && arguments.size() == 1).flatMap(arguments -> arguments.get(0).toClassOrInterfaceType()).orElse(type);
  }
}
