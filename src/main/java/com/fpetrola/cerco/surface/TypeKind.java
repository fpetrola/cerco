package com.fpetrola.cerco.surface;

import com.github.javaparser.ast.body.TypeDeclaration;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * What kind of type a declaration is, by the word a seal writes for it, and what that says of what it declares: an
 * interface promises its methods and makes them public unless private, an annotation makes its members public, a
 * class, record or enum offers what its modifiers say.
 */
enum TypeKind {
  RECORD("record", TypeDeclaration::isRecordDeclaration, Openness.PACKAGE, MemberKind.OFFER, MemberKind.ENTRANCE),
  ENUM("enum", TypeDeclaration::isEnumDeclaration, Openness.PACKAGE, MemberKind.OFFER, MemberKind.ENTRANCE),
  ANNOTATION("annotation", TypeDeclaration::isAnnotationDeclaration, Openness.PUBLIC, MemberKind.OFFER,
      MemberKind.ENTRANCE),
  INTERFACE("interface", type -> type.isClassOrInterfaceDeclaration()
      && type.asClassOrInterfaceDeclaration().isInterface(), Openness.PUBLIC, MemberKind.PROMISE, MemberKind.PROMISE),
  CLASS("class", type -> type.isClassOrInterfaceDeclaration() && !type.asClassOrInterfaceDeclaration().isInterface(),
      Openness.PACKAGE, MemberKind.OFFER, MemberKind.ENTRANCE);

  private final String word;
  private final Predicate<TypeDeclaration<?>> declares;
  private final Openness unsaid;
  private final MemberKind operations;
  private final MemberKind entrances;

  TypeKind(String word, Predicate<TypeDeclaration<?>> declares, Openness unsaid, MemberKind operations,
      MemberKind entrances) {
    this.word = word;
    this.declares = declares;
    this.unsaid = unsaid;
    this.operations = operations;
    this.entrances = entrances;
  }

  /** The kind of this declaration; every declaration is one of them, CLASS only stands in for an unforeseen one. */
  static TypeKind of(TypeDeclaration<?> type) {
    return Stream.of(values()).filter(kind -> kind.declares.test(type)).findFirst().orElse(CLASS);
  }

  /** The signature of a type of this kind. */
  Signature signature(String type) {
    return Signature.ofType(type, word);
  }

  /** How open a member declared here is when its modifiers do not say public nor private. */
  Openness unsaid() {
    return unsaid;
  }

  /** How the type itself, and each method it declares, reaches others. */
  MemberKind operations() {
    return operations;
  }

  /** How a constructor or a static method it declares reaches others: a promise in an interface. */
  MemberKind entrances() {
    return entrances;
  }
}
