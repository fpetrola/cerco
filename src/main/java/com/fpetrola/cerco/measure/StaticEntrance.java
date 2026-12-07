package com.fpetrola.cerco.measure;

import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import java.util.List;
import java.util.Optional;

/**
 * How a non-private static method may stand as an entrance to its type: by its name (main, or a factory prefix) or
 * by its shape (it answers its own type, bare, qualified by its outer type, or in an Optional). One definition for no-static-method and for the survey's mirror.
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

  /** It answers its own type: bare, written with its outer type, or in an Optional. */
  private boolean byShape(MethodDeclaration method) {
    Optional<String> returned = method.getType().toClassOrInterfaceType().map(this::unwrapped)
        .map(ClassOrInterfaceType::getNameAsString);
    return method.findAncestor(TypeDeclaration.class).map(TypeDeclaration::getNameAsString)
        .filter(own -> returned.filter(own::equals).isPresent()).isPresent();
  }

  /** The type an Optional holds; any other type as it is. */
  private ClassOrInterfaceType unwrapped(ClassOrInterfaceType type) {
    return type.getTypeArguments().filter(arguments -> type.getNameAsString().equals(OPTIONAL)
        && arguments.size() == 1).flatMap(arguments -> arguments.get(0).toClassOrInterfaceType()).orElse(type);
  }
}
