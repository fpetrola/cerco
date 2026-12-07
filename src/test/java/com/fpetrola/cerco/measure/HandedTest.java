package com.fpetrola.cerco.measure;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fpetrola.cerco.engine.Parser;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.SourceFile;
import com.fpetrola.cerco.project.Declared;
import com.fpetrola.cerco.project.Project;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** What a method is handed, resolved against the project through the imports of its file (plan, paso 2, F3). */
class HandedTest {
  private final Path root = Path.of("/project");
  private final List<ParsedFile> files = new ArrayList<>();
  private final Project project = new Project();

  private void file(String name, String code) {
    ParsedFile parsed = new Parser().parse(new SourceFile(root, root.resolve("src/main/java/" + name)), code);
    files.add(parsed);
    project.learn(parsed);
  }

  private Handed handed(String file, String method) {
    project.markWhole();
    ParsedFile parsed = files.stream().filter(one -> one.name().endsWith(file)).findFirst().orElseThrow();
    MethodDeclaration declared = parsed.unit().orElseThrow().findFirst(MethodDeclaration.class,
        one -> one.getNameAsString().equals(method)).orElseThrow();
    return new Handed(declared, parsed.unit().orElseThrow(), project);
  }

  private List<String> names(List<Parameter> parameters) {
    return parameters.stream().map(Parameter::getNameAsString).toList();
  }

  private void graph() {
    file("q/PackageGraph.java", "package q; class PackageGraph { record Node(String name) {} }");
  }

  @Test
  void aLibraryTypeImportedByNameIsNotTheProjectsHomonym() {
    graph();
    file("p/NameScope.java", "package p; import com.github.javaparser.ast.Node;"
        + " class NameScope { boolean packaged(Node node) { return node.getParentNode().isPresent(); } }");
    assertEquals(List.of(), names(handed("NameScope.java", "packaged").ofTheProject()));
  }

  @Test
  void aTypeWrittenWithItsOuterOneIsTheProjects() {
    file("a/OwedLedger.java", "package a; public class OwedLedger { public record Entry(String id) {} }");
    file("a/AutopsyDesk.java", "package a; class AutopsyDesk { String withSymptom(String text, OwedLedger.Entry entry)"
        + " { return text + entry.id(); } }");
    Handed handed = handed("AutopsyDesk.java", "withSymptom");
    assertEquals(List.of("entry"), names(handed.ofTheProject()));
    assertEquals(Optional.of("a.OwedLedger.Entry"), handed.workedOn(handed.ofTheProject()).map(Declared::qualified));
  }

  /** As guia's CellTable.among (a2408ac, CellTable.java:75): `before` is only an argument and a field read. */
  @Test
  void aNestedTypeOfTheFileIsTheProjectsAndANameOnlyPassedOnIsUsedButNotSentAMessage() {
    file("g/CellTable.java", "package g; import java.util.List; class CellTable<K> {"
        + " private int among(List<Row> siblings, Row before, K parent) { int at = siblings.indexOf(before);"
        + " if (at < 0) { throw new IllegalArgumentException(\"row [\" + before.key + \"] is not a row of [\""
        + " + parent + \"]\"); } return at; }"
        + " private final class Row { K key; boolean open; } }");
    Handed handed = handed("CellTable.java", "among");
    assertEquals(List.of("before"), names(handed.ofTheProject()));
    assertEquals(List.of("siblings", "before"), names(handed.holdingTheProject()));
    assertEquals(Optional.empty(), handed.workedOn(handed.ofTheProject()));
    assertEquals(List.of("before"), names(handed.used()));
    assertEquals(Optional.of("g.CellTable.Row"), handed.target().map(Declared::qualified));
  }

  @Test
  void aProjectParameterIsUsedBySendingItAMessageReadingItOrPassingItOn() {
    file("p/A.java", "package p; class A { int size; int a() { return 1; } }");
    file("p/U.java", "package p; class U { int sent(A a) { return a.a(); } int read(A a) { return a.size; }"
        + " int passed(A a) { return String.valueOf(a).length(); } int held(A a, A b) { return 1; }"
        + " int two(A a, A b) { return a.size + b.size; } }");
    assertEquals(List.of("a"), names(handed("U.java", "sent").used()));
    assertEquals(List.of("a"), names(handed("U.java", "read").used()));
    assertEquals(List.of("a"), names(handed("U.java", "passed").used()));
    assertEquals(List.of(), names(handed("U.java", "held").used()));
    assertEquals(Optional.empty(), handed("U.java", "held").target());
    assertEquals(List.of("a", "b"), names(handed("U.java", "two").used()));
    assertEquals(Optional.empty(), handed("U.java", "two").target(), "two used and none sent a message: no one owner");
  }

  @Test
  void theOneItWorksOnIsTheOneSentMostMessagesTheFirstOnATie() {
    file("p/A.java", "package p; class A { int a() { return 1; } int b() { return 2; } }");
    file("p/B.java", "package p; class B { int c() { return 3; } }");
    file("p/U.java", "package p; class U { int both(B b, A a) { return a.a() + a.b() + b.c(); }"
        + " int tie(B b, A a) { return a.a() + b.c(); } int none(A a, B b) { return 1; } }");
    assertEquals(Optional.of("p.A"), handed("U.java", "both").workedOn(handed("U.java", "both").ofTheProject())
        .map(Declared::qualified));
    assertEquals(Optional.of("p.B"), handed("U.java", "tie").workedOn(handed("U.java", "tie").ofTheProject())
        .map(Declared::qualified));
    assertEquals(Optional.empty(), handed("U.java", "none").workedOn(handed("U.java", "none").ofTheProject()));
  }

  @Test
  void whatItWorksOnOutsideTheProjectIsToldApartFromTheJdk() {
    file("p/W.java", "package p; import com.github.javaparser.ast.Node; import java.util.List;"
        + " class W { int lib(Node node) { return node.getChildNodes().size(); }"
        + " int jdk(List<String> list) { return list.size(); } int prim(int x) { return x; } }");
    assertEquals(Optional.of(Handed.Origin.LIBRARY), handed("W.java", "lib").outside());
    assertEquals(Optional.of(Handed.Origin.JDK), handed("W.java", "jdk").outside());
    assertEquals(Optional.empty(), handed("W.java", "prim").outside());
  }
}
