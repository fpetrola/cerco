package com.fpetrola.cerco.surface;

import java.util.regex.Pattern;

/**
 * One line of the surface: a type, `p.Box class`, or a member of one, `p.Box#show(String): void`, a generic method
 * with its type parameters first, `<T> p.Box#held(Supplier<T>): T`. It is what a seal keeps and what a person signs;
 * the only place that reads the parts of that text.
 */
public record Signature(String text) implements Comparable<Signature> {

  /** A type of this kind word: class, interface, record, enum or annotation. */
  static Signature ofType(String type, String kind) {
    return new Signature(type + " " + kind);
  }

  /** A member of a type, as a seal lists it under the type: its type parameters, if any, come first. */
  static Signature ofMember(String type, String member) {
    Signature listed = new Signature(member);
    return new Signature(listed.generics() + type + "#" + listed.bare());
  }

  /** Whether it is a type, not a member of one. */
  boolean isType() {
    return bare().indexOf('#') < 0;
  }

  /** The type it is, or the type it is a member of, qualified. */
  String type() {
    String bare = bare();
    int hash = bare.indexOf('#');
    int space = bare.lastIndexOf(' ');
    return hash >= 0 ? bare.substring(0, hash) : space < 0 ? bare : bare.substring(0, space);
  }

  /** The kind word of a type: class, interface, record, enum or annotation. */
  String kind() {
    return bare().substring(bare().lastIndexOf(' ') + 1);
  }

  /** The member as a seal lists it under its type: its type parameters, then what follows the type. */
  String member() {
    return generics() + bare().substring(bare().indexOf('#') + 1);
  }

  /** How a caller says it: the simple name of a type or of a constructor's type, the name of any other member. */
  String name() {
    String type = type();
    return isType() || constructs() ? type.substring(type.lastIndexOf('.') + 1) : own();
  }

  /**
   * Whether this text names it, read from the text alone: a type by its simple name, a constructor by `new Type` or
   * `Type::new`, any other member by its name. Lexical on purpose: the test is what the agent wrote first, and naming
   * is what it can be asked to show.
   */
  boolean namedIn(String said) {
    String type = simple();
    if (isType()) {
      return word(type).matcher(said).find();
    }
    if (constructs()) {
      return Pattern.compile("new\\s+" + Pattern.quote(type) + "\\b|\\b" + Pattern.quote(type) + "::new")
          .matcher(said).find();
    }
    return word(own()).matcher(said).find();
  }

  /** Whether its text says this: `Type#member`, or any part of a signature. */
  boolean says(String fragment) {
    return text.contains(fragment);
  }

  @Override
  public int compareTo(Signature other) {
    return text.compareTo(other.text);
  }

  @Override
  public String toString() {
    return text;
  }

  /** Whether it is a constructor. */
  private boolean constructs() {
    return own().equals("<init>");
  }

  /** The name of a member, before its parameters or its type. */
  private String own() {
    return bare().substring(bare().indexOf('#') + 1).split("[(:]", 2)[0].strip();
  }

  /** The simple name of its type, as source code writes it, nested or binary. */
  private String simple() {
    String type = type().replaceFirst("<.*", "");
    return type.substring(Math.max(type.lastIndexOf('.'), type.lastIndexOf('$')) + 1);
  }

  private Pattern word(String name) {
    return Pattern.compile("\\b" + Pattern.quote(name) + "\\b");
  }

  /** What follows the type parameters. */
  private String bare() {
    return text.substring(generics().length());
  }

  /** The type parameters a generic method's signature starts with, `<T> ` included; empty when it has none. */
  private String generics() {
    if (!text.startsWith("<")) {
      return "";
    }
    int depth = 0;
    for (int at = 0; at < text.length(); at++) {
      depth += text.charAt(at) == '<' ? 1 : text.charAt(at) == '>' ? -1 : 0;
      if (depth == 0) {
        return text.startsWith(" ", at + 1) ? text.substring(0, at + 2) : "";
      }
    }
    return "";
  }
}
