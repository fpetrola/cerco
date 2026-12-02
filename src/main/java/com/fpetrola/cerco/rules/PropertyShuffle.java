package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.MissingModel;
import com.fpetrola.cerco.model.ParsedFile;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.expr.MethodCallExpr;
import java.util.List;
import java.util.Optional;

/**
 * A call that sets one property of another object to what a different property of that same object holds,
 * `x.setA(x.getB())`: the caller moves state inside an object it does not own, a transition the object should name.
 * Born from an autopsy of oozx, where RETN was `state.setIff1(state.isIff2())` and the NMI
 * `state.setIff2(state.isIff1())`, the interrupt flip-flops' protocol written by their callers.
 */
public final class PropertyShuffle extends FoundInPlaceRule {

  private static final RuleCard CARD = new RuleCard("property-shuffle",
      "tell, don't ask: a transition between two parts of an object's state belongs to that object",
      "a property of another object is set to a different property of that same object: the caller moves "
          + "state inside an object it does not own",
      "give the object a method named for the transition (enterNmi(), leaveNmi(), restore()) and call it",
      new Diagnosis("an isX() that wraps the getter, or the setter under another name: the caller still decides",
          new Hypothesis(MissingModel.BEHAVIOUR_NOT_ON_OWNER,
              "what is asked and what is decided belong to the same object",
              "give the owner the operation and call it"),
          new Hypothesis(MissingModel.STATE_WITHOUT_AN_OBJECT,
              "a flag or a mode of the owner is being driven",
              "the owner changes its own mode, or the mode becomes an object"),
          new Hypothesis(MissingModel.KNOWLEDGE_WITHOUT_ONE_OWNER,
              "the two properties hold the same fact",
              "one property, the other derived")));

  public PropertyShuffle() {
    super(CARD);
  }

  @Override
  protected List<Finding> sites(ParsedFile file, CompilationUnit unit) {
    return unit.findAll(MethodCallExpr.class).stream().filter(this::shuffles)
        .map(call -> finding(file, call,
            "`" + clipped(call.toString()) + "` moves one property of an object into another, in "
                + new Spot(call).member(), new Spot(call).member(), clipped(call.toString()))).toList();
  }

  private boolean shuffles(MethodCallExpr set) {
    Optional<String> setter = Accessor.WORD_SETTER.property(set.getNameAsString());
    if (setter.isEmpty() || set.getArguments().size() != 1 || new Call(set).receiver().isEmpty()
        || !set.getArgument(0).isMethodCallExpr()) {
      return false;
    }
    MethodCallExpr get = set.getArgument(0).asMethodCallExpr();
    Optional<String> getter = Accessor.GETTER.property(get.getNameAsString());
    return getter.isPresent() && get.getArguments().isEmpty()
        && new Call(get).receiver().equals(new Call(set).receiver())
        && !getter.equals(setter);
  }
}
