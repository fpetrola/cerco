package com.fpetrola.cerco;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * The hooks run from the bare plugin jar, with nothing but the JDK on the class path: what they reach (hooks, json,
 * io, model.Layout and model.HookNotice) names no library and no other part of cerco. A test and not a rule: it says
 * where cerco's own packages stand, not how a project should be designed.
 */
class ArchitectureTest {
  private static final Path MAIN = Path.of("src/main/java/com/fpetrola/cerco");
  /** The packages the hooks reach whole, and the two types of another they reach. */
  private static final Set<String> REACHED = Set.of("hooks", "json", "io", "model.Layout", "model.HookNotice");
  private static final Path LAYOUT = MAIN.resolve("model/Layout.java");
  private static final List<String> LIBRARIES = List.of("com.fasterxml", "org.yaml", "com.github.javaparser",
      "org.apache.maven");
  private static final Pattern CERCO = Pattern.compile("com\\.fpetrola\\.cerco\\.(\\w+)\\.([A-Z]\\w*)");
  private static final Pattern COMMENT = Pattern.compile("(?s)/\\*.*?\\*/|//[^\\n]*");

  private List<Path> reachedByTheHooks() throws IOException {
    List<Path> files = new ArrayList<>();
    for (String pack : REACHED.stream().filter(name -> !name.contains(".")).sorted().toList()) {
      try (Stream<Path> each = Files.list(MAIN.resolve(pack))) {
        each.filter(file -> file.toString().endsWith(".java")).sorted().forEach(files::add);
      }
    }
    REACHED.stream().filter(name -> name.contains(".")).sorted()
        .forEach(type -> files.add(MAIN.resolve(type.replace('.', '/') + ".java")));
    return files;
  }

  private boolean reachable(String pack, String type) {
    return REACHED.contains(pack) || REACHED.contains(pack + "." + type);
  }

  @Test
  void whatTheHooksReachImportsNoLibrary() throws IOException {
    List<String> wrong = new ArrayList<>();
    for (Path file : reachedByTheHooks()) {
      String code = COMMENT.matcher(Files.readString(file)).replaceAll("");
      LIBRARIES.stream().filter(code::contains).forEach(library -> wrong.add(file + " names " + library));
    }
    assertEquals(List.of(), wrong);
  }

  @Test
  void whatTheHooksReachNamesNothingOfCercoBeyondIt() throws IOException {
    List<String> wrong = new ArrayList<>();
    for (Path file : reachedByTheHooks()) {
      Matcher named = CERCO.matcher(COMMENT.matcher(Files.readString(file)).replaceAll(""));
      while (named.find()) {
        if (!reachable(named.group(1), named.group(2))) {
          wrong.add(file + " names " + named.group());
        }
      }
    }
    assertEquals(List.of(), wrong);
  }

  /** The markdown forms are shared by autopsy and surface, which must not depend on each other: only the JDK. */
  @Test
  void theFormsImportOnlyTheJdkAndNameNothingElseOfCerco() throws IOException {
    List<String> wrong = new ArrayList<>();
    try (Stream<Path> each = Files.list(MAIN.resolve("form"))) {
      for (Path file : each.filter(one -> one.toString().endsWith(".java")).sorted().toList()) {
        String code = COMMENT.matcher(Files.readString(file)).replaceAll("");
        code.lines().map(String::strip).filter(line -> line.startsWith("import "))
            .filter(line -> !line.matches("import (static )?java\\..*")).forEach(line -> wrong.add(file + ": " + line));
        Matcher named = CERCO.matcher(code);
        while (named.find()) {
          if (!named.group(1).equals("form")) {
            wrong.add(file + " names " + named.group());
          }
        }
      }
    }
    assertEquals(List.of(), wrong);
  }

  /** Layout shares its package with types the hooks must not load; it names none of them. */
  @Test
  void layoutNamesNoOtherTypeOfItsPackage() throws IOException {
    String code = COMMENT.matcher(Files.readString(LAYOUT)).replaceAll("");
    List<String> wrong = new ArrayList<>();
    try (Stream<Path> model = Files.list(LAYOUT.getParent())) {
      model.filter(file -> !file.equals(LAYOUT)).map(file -> file.getFileName().toString())
          .filter(name -> name.endsWith(".java")).map(name -> name.substring(0, name.length() - ".java".length()))
          .filter(type -> Pattern.compile("\\b" + type + "\\b").matcher(code).find()).forEach(wrong::add);
    }
    assertEquals(List.of(), wrong);
  }
}
