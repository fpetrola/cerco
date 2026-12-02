package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.MissingModel;
import com.fpetrola.cerco.model.ParsedFile;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.expr.InstanceOfExpr;
import com.github.javaparser.ast.stmt.ForEachStmt;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Two or more loops in one file over the same call, each testing its element for the same type: the class keeps
 * asking a mixed collection for one kind of part it should hold itself. Born from an autopsy of oozx, where the desk
 * walked `desktop.getAllFrames()` testing for its machine windows in every question about its machines, and so had
 * two different answers for the machine in use.
 */
public final class RefilteredByType extends FoundInPlaceRule {

  /** What a loop picks out: the elements of one call, tested for one type. */
  private record Picked(String iterable, String type) {
  }

  @Override
  public String id() {
    return "refiltered-by-type";
  }

  @Override
  public String principle() {
    return "a container that needs its parts by kind keeps them by kind";
  }

  @Override
  public String description() {
    return "several loops over the same collection test each element for the same type: which elements are of that "
        + "kind is a fact the class re-derives every time instead of keeping";
  }

  @Override
  public String remedy() {
    return "keep the elements of that kind where they are added and removed (a typed list or map) and ask it";
  }

  @Override
  public Diagnosis diagnosis() {
    return new Diagnosis("a static method that filters, called from both loops",
        new Hypothesis(MissingModel.STRUCTURE_WALKED_FROM_OUTSIDE,
            "the collection is another object's",
            "its owner keeps the typed subset, or offers the walk"),
        new Hypothesis(MissingModel.DISPATCH_FROM_OUTSIDE,
            "each loop then does something different per type",
            "a visitor the elements accept"));
  }

  @Override
  protected List<Finding> sites(ParsedFile file, CompilationUnit unit) {
    Map<Picked, List<ForEachStmt>> loops = new LinkedHashMap<>();
    unit.findAll(ForEachStmt.class).stream().filter(loop -> loop.getIterable().isMethodCallExpr())
        .forEach(loop -> tested(loop).forEach(type -> loops.computeIfAbsent(
            new Picked(clipped(loop.getIterable().toString()), type), key -> new ArrayList<>()).add(loop)));
    return loops.entrySet().stream().filter(entry -> entry.getValue().size() >= 2).map(entry -> {
      ForEachStmt first = entry.getValue().get(0);
      return finding(file, first, entry.getValue().size() + " loops over `"
          + entry.getKey().iterable() + "` pick out " + entry.getKey().type() + ", in " + enclosing.of(first),
          enclosing.of(first), entry.getKey().iterable(), entry.getKey().type());
    }).toList();
  }

  /** The types the loop's own element is tested for in its body. */
  private Stream<String> tested(ForEachStmt loop) {
    String element = loop.getVariableDeclarator().getNameAsString();
    return loop.getBody().findAll(InstanceOfExpr.class).stream()
        .filter(test -> test.getExpression().isNameExpr()
            && test.getExpression().asNameExpr().getNameAsString().equals(element))
        .map(test -> test.getType().asString()).distinct();
  }
}
