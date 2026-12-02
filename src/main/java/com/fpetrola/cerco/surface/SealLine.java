package com.fpetrola.cerco.surface;

import java.util.Optional;

/**
 * One line of a seal file as cerco writes it: the heading of a type, its kind, one of its members, or anything else
 * (the comment, the module, `types:`, `members:`); in the .txt of versions before 0.23, a whole signature. Read in
 * order, each line says under which type the next ones sit and which signature, if any, it holds.
 */
sealed interface SealLine {

  /** A line of the YAML seal. */
  static SealLine parse(String line) {
    String strip = line.strip();
    if (line.startsWith("  ") && !line.startsWith("   ") && strip.endsWith(":")) {
      return new Heading(new YamlScalar(strip.substring(0, strip.length() - 1)).unquoted());
    }
    if (strip.startsWith("kind: ")) {
      return new Kind(strip.substring("kind: ".length()).strip());
    }
    return strip.startsWith("- ") ? new Entry(new YamlScalar(strip.substring(2)).unquoted()) : new Other();
  }

  /** A line of the one-signature-per-line seal of versions before 0.23. */
  static SealLine parseLegacy(String line) {
    return line.isBlank() ? new Other() : new Whole(new Signature(line));
  }

  /** The type the lines after it sit under, given the type this one sits under. */
  default String typeAfter(String type) {
    return type;
  }

  /** The signature this line holds, under that type; none for a line that holds none. */
  default Optional<Signature> signature(String type) {
    return Optional.empty();
  }

  /** `  "p.Box":`, the type the next lines speak of. */
  record Heading(String type) implements SealLine {
    @Override
    public String typeAfter(String above) {
      return type;
    }
  }

  /** `    kind: class`, the type itself. */
  record Kind(String kind) implements SealLine {
    @Override
    public Optional<Signature> signature(String type) {
      return Optional.of(Signature.ofType(type, kind));
    }
  }

  /** `      - "show(String): void"`, a member of the type. */
  record Entry(String member) implements SealLine {
    @Override
    public Optional<Signature> signature(String type) {
      return Optional.of(Signature.ofMember(type, member));
    }
  }

  /** A whole signature, as the .txt of earlier versions kept it. */
  record Whole(Signature whole) implements SealLine {
    @Override
    public Optional<Signature> signature(String type) {
      return Optional.of(whole);
    }
  }

  /** Any other line: it holds no signature and leaves the type as it was. */
  record Other() implements SealLine {
  }
}
