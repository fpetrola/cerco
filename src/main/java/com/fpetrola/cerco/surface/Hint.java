package com.fpetrola.cerco.surface;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * What a sealed signature says that a model usually should say with a type of its own: a text, any object, a flag
 * that picks behaviour, or behaviour handed over as a function. Each one knows the written types that say it.
 */
public enum Hint {
  TEXT("String", ".*\\bString\\b.*"), OBJECT("Object", ".*\\bObject\\b.*"),
  /** Only a parameter picks behaviour: a method that answers a boolean is a question. */
  FLAG("boolean", "boolean|Boolean") {
    @Override
    boolean saidByAnswer(String written) {
      return false;
    }
  },
  FUNCTION("function", "([\\w.]*\\.)?(Runnable|Callable|\\w*(Function|Supplier|Consumer|Predicate|Operator))(<.*)?");

  private final String word;
  private final Pattern written;

  Hint(String word, String written) {
    this.word = word;
    this.written = Pattern.compile(written);
  }

  /** What a signature says by the types its parameters take and the type it answers, if it answers one. */
  static Set<Hint> of(List<String> parameters, Optional<String> answer) {
    Set<Hint> said = EnumSet.noneOf(Hint.class);
    Stream.of(values()).filter(hint -> parameters.stream().anyMatch(hint::saidBy)
        || answer.filter(hint::saidByAnswer).isPresent()).forEach(said::add);
    return said;
  }

  public String word() {
    return word;
  }

  /** Whether a parameter of this written type says it. */
  boolean saidBy(String type) {
    return written.matcher(type).matches();
  }

  /** Whether answering this written type says it. */
  boolean saidByAnswer(String type) {
    return saidBy(type);
  }
}
