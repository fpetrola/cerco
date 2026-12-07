package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.project.ConceptWord;
import com.fpetrola.cerco.project.Declared;
import java.util.List;
import java.util.Optional;

/**
 * The type of the project named after a concept that travels as a primitive, read against that primitive: a value
 * when all it keeps is one field of the primitive's type (`Chord(String text)` for `String chord`), a whole the
 * primitive is a part of otherwise (`Rule` with `id()` for `String rule`). Read on signatures, never on bodies.
 */
record NamedType(Declared type, String primitive) {

  /** Whether the type keeps nothing but one field of the primitive's type: then it is the concept. */
  boolean value() {
    return type.keepsOnly(primitive);
  }

  /**
   * The part the primitive is, when the type says it in exactly one field or query of the primitive's type named by
   * a suffix (`id`, `name`, `key`...): `Rule` and `id()` give `RuleId`. Nothing is made up otherwise.
   */
  Optional<SuggestedName> part() {
    List<String> parts = type.namesOf(primitive).stream().filter(name -> new ConceptWord(name).part()).toList();
    return Optional.of(parts).filter(one -> one.size() == 1).map(one -> SuggestedName.part(type, one.get(0)));
  }
}
