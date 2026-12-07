package com.fpetrola.cerco.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.ParsedFile;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * state-asked-through-queries follows the field, not the form of the question (paso 2, F5): a query whose
 * whole body tests one field stands for that field, a yes-or-no query asked of a field is a question about it, and
 * different questions about one field add up. Each cheap way out of the rule has a test that says where it lands.
 */
class StateAskedExitsTest {

  /** The plain forms are the active rule's: a field asked plainly in three methods is no finding here. */
  @Test
  void aFieldThePlainFormsAlreadyAskInThreeMethodsIsTheActiveRules() {
    String source = "package p; class Order { Status status; int a() { return status == Status.NEW ? 1 : 0; }"
        + " int b() { return status == Status.PAID ? 2 : 0; } int c() { return status == Status.SENT ? 3 : 0; } }"
        + STATUS;
    assertEquals(List.of(), found(new StateAskedThroughQueries(), source));
    assertEquals(1, found(new StateAskedAcrossMethods(), source).size());
  }

  /** The active rule reads as in 0.37.0: a query that hides the test is not its finding. */
  @Test
  void theActiveRuleDoesNotFollowQueries() {
    String source = "package p; class Order { Status status; boolean isPaid() { return status == Status.PAID; }"
        + " int a() { return isPaid() ? 1 : 0; } int b() { return isPaid() ? 2 : 0; } int c() {"
        + " return status.equals(Status.NEW) ? 3 : 0; } }" + STATUS;
    assertEquals(List.of(), found(new StateAskedAcrossMethods(), source));
    assertEquals(1, found(new StateAskedThroughQueries(), source).size());
  }

  private final Snippets snippets = new Snippets();
  private static final String STATUS = " enum Status { NEW, PAID, SENT }";

  private List<Finding> found(Rule rule, String... sources) {
    List<ParsedFile> files = new ArrayList<>();
    for (String source : sources) {
      files.add(snippets.parse("src/main/java/p/F" + files.size() + ".java", source));
    }
    return new WholeProjectTrial().of(rule, files);
  }

  private List<String> details(Rule rule, String... sources) {
    return found(rule, sources).stream().map(Finding::detail).toList();
  }

  @Test
  void aQueryThatOnlyTestsTheFieldIsTheField() {
    List<Finding> found = found(new StateAskedThroughQueries(), "package p; class Order { Status status;"
        + " boolean isPaid() { return status == Status.PAID; } void pay() { status = Status.PAID; }"
        + " int a() { if (isPaid()) { return 1; } return 0; } int b() { return isPaid() ? 2 : 0; }"
        + " int c() { if (this.isPaid() && a() > 0) { return 3; } return 0; } }" + STATUS);
    assertEquals(List.of("`status` is asked in 3 methods of p.Order: a(), b(), c(); through isPaid()"),
        found.stream().map(Finding::detail).toList());
    assertEquals("src/main/java/p/F0.java|p.Order.status", found.get(0).key().text());
  }

  @Test
  void differentQuestionsAboutOneFieldAddUp() {
    assertEquals(List.of("`status` is asked in 3 methods of p.Order: a(), b(), c(); through isPaid(), isSettled()"),
        details(new StateAskedThroughQueries(), "package p; class Order { Status status;"
            + " boolean isPaid() { return status == Status.PAID; } boolean isSettled() { return status != Status.NEW; }"
            + " int a() { if (isPaid()) { return 1; } return 0; } int b() { return isSettled() ? 2 : 0; }"
            + " int c() { if (status == Status.SENT) { return 3; } return 0; } }" + STATUS));
  }

  @Test
  void aYesOrNoQueryOrAKindAskedOfTheFieldIsAboutTheField() {
    assertEquals(List.of("`mode` is asked in 3 methods of p.Reader: a(), b(), c()",
        "`shape` is asked in 3 methods of p.Reader: d(), e(), f()"),
        details(new StateAskedThroughQueries(), "package p; class Reader { Mode mode; Shape shape;"
            + " int a() { return mode.isRaw() ? 1 : 0; } int b() { while (!mode.isRaw()) { return 2; } return 0; }"
            + " int c() { if (mode.hasEcho() || mode.isRaw()) { return 3; } return 0; }"
            + " int d() { return shape.kind() == Kind.ROUND ? 1 : 0; } int e() { if (shape.kind() != Kind.FLAT) {"
            + " return 2; } return 0; } int f() { return Kind.ROUND.equals(shape.kind()) ? 3 : 0; } }"
            + " interface Mode { boolean isRaw(); boolean hasEcho(); } interface Shape { Kind kind(); }"
            + " enum Kind { ROUND, FLAT }"));
  }

  @Test
  void whatTheJdkAnswersOfAnyObjectAndOnlyTwoMethodsAreNoState() {
    assertEquals(List.of(), details(new StateAskedThroughQueries(), "package p; class Bag {"
        + " java.util.List<String> items; java.util.Optional<String> name; Mode mode;"
        + " int a() { return items.isEmpty() ? 0 : 1; } int b() { if (name.isPresent()) { return 2; } return 0; }"
        + " int c() { if (items.isEmpty()) { return 3; } return 0; } int d() { return mode.isRaw() ? 1 : 0; }"
        + " int e() { return mode.isRaw() ? 2 : 0; } } interface Mode { boolean isRaw(); }"));
  }

  @Test
  void aValueOrAQueryOfAJdkTypeIsNoState() {
    assertEquals(List.of(), details(new StateAskedThroughQueries(), "package p; import java.util.List;"
        + " import java.util.concurrent.atomic.AtomicInteger; import java.net.Socket;"
        + " import java.util.concurrent.ExecutorService; import java.util.concurrent.locks.ReentrantLock;"
        + " class Pool { static final int MAX = 9; static final int LIMIT = 3; List<String> items; String name;"
        + " AtomicInteger counter; Socket socket; ExecutorService executor; ReentrantLock lock;"
        + " int a() { if (items.size() == MAX || name.length() == LIMIT || counter.get() == LIMIT) { return 1; }"
        + " return 0; } int b() { return items.size() == MAX && socket.isClosed() ? 2 : 0; }"
        + " int c() { while (name.length() == LIMIT || executor.isShutdown()) { return 3; } return 0; }"
        + " int d() { return lock.isLocked() || counter.get() == LIMIT ? 4 : 0; }"
        + " int e() { if (socket.isClosed() && executor.isShutdown() && lock.isLocked()) { return 5; } return 0; } }"));
  }

  @Test
  void aYesOrNoQueryOfAFieldOfAnotherTypeStillCountsWhenItsTypeIsNotTheJdks() {
    assertEquals(1, found(new StateAskedThroughQueries(), "package p; import com.lib.Socket; class Link {"
        + " Socket socket; int a() { return socket.isClosed() ? 1 : 0; } int b() { if (socket.isClosed()) {"
        + " return 2; } return 0; } int c() { return !socket.isClosed() ? 3 : 0; } }").size());
  }

  @Test
  void theBareFieldAndItsWrapperAreOneFinding() {
    assertEquals(1, found(new StateAskedThroughQueries(), "package p; class Deck { boolean playing;"
        + " boolean isPlaying() { return playing; } int a() { return playing ? 1 : 0; }"
        + " int b() { if (!playing) { return 2; } return 0; } int c() { return isPlaying() ? 3 : 0; }"
        + " int d() { if (isPlaying()) { return 4; } return 0; } }").size());
  }

  /** Way out: one wrapper per place, each named its own way. Still the field. */
  @Test
  void aWrapperPerPlaceWithItsOwnNameIsStillTheField() {
    assertEquals(List.of("`status` is asked in 3 methods of p.Order: a(), b(), c(); through hasMoney(), isDone(),"
        + " isPaid()"), details(new StateAskedThroughQueries(), "package p; class Order { Status status;"
        + " boolean isPaid() { return status == Status.PAID; } boolean isDone() { return Status.PAID == status; }"
        + " boolean hasMoney() { return this.status.equals(Status.PAID); }"
        + " int a() { return isPaid() ? 1 : 0; } int b() { return isDone() ? 2 : 0; }"
        + " int c() { return hasMoney() ? 3 : 0; } }" + STATUS));
  }

  /**
   * Way out: the same question asked from another class. When those methods use nothing of their own object,
   * method-ignores-its-object (a candidate) sees them; when they do, no rule does: an open way out, written in the
   * record of the rule.
   */
  @Test
  void theQuestionMovedToAnotherClassFallsToMethodIgnoresItsObjectOrIsOpen() {
    String order = "package p; public class Order { Status status;"
        + " public boolean isPaid() { return status == Status.PAID; } }" + STATUS;
    String bare = "package p; class Checkout { int a(Order order) { return order.isPaid() ? 1 : 0; }"
        + " int b(Order order) { if (order.isPaid()) { return 2; } return 0; }"
        + " int c(Order order) { if (!order.isPaid()) { return 3; } return 0; } }";
    assertEquals(List.of(), found(new StateAskedThroughQueries(), order, bare));
    assertEquals(List.of("3 of the 3 methods of p.Checkout use nothing of its object (100%): a(Order), b(Order),"
        + " c(Order)"), details(new MethodIgnoresItsObject(), order, bare));
    String busy = bare.replace("class Checkout {", "class Checkout { int n;").replace("? 1 : 0", "? n : 0")
        .replace("return 2;", "return n;").replace("return 3;", "return n;");
    assertEquals(List.of(), found(new MethodIgnoresItsObject(), order, busy), "the open way out");
  }

  /** Way out: a map from each value to a lambda. dispatch-by-key, a held candidate, sees it. */
  @Test
  void aMapOfLambdasByValueIsDispatchByKey() {
    String source = "package p; import java.util.Map; import java.util.function.Supplier; class Order {"
        + " Status status; Map<Status, Supplier<Integer>> byStatus = Map.of(Status.NEW, () -> 1, Status.PAID, () -> 2);"
        + " int a() { return byStatus.get(status).get(); } int b() { return byStatus.get(status).get() + 1; }"
        + " int c() { return byStatus.get(status).get() * 2; } }" + STATUS;
    assertEquals(List.of(), found(new StateAskedThroughQueries(), source));
    assertEquals(List.of("`byStatus` in p.Order maps a key to code: Map<Status,Supplier<Integer>>"),
        details(new DispatchByKey(), source));
  }

  /** Way out: a state type that only answers isPaid(), asked in each method. Still the field. */
  @Test
  void anEmptyStateTypeAskedInEachMethodIsStillTheField() {
    List<String> found = details(new StateAskedThroughQueries(), "package p; class Order { OrderState state;"
        + " void pay() { state = new Paid(); } int a() { return state.isPaid() ? 1 : 0; }"
        + " int b() { if (state.isPaid()) { return 2; } return 0; } int c() { return !state.isPaid() ? 3 : 0; } }"
        + " interface OrderState { boolean isPaid(); } class Paid implements OrderState {"
        + " public boolean isPaid() { return true; } } class Open implements OrderState {"
        + " public boolean isPaid() { return false; } }");
    assertEquals(List.of("`state` is asked in 3 methods of p.Order: a(), b(), c()"), found);
  }

  @Test
  void theReadingSuggestsANameForTheStateOrTheStrategy() {
    List<Finding> state = found(new StateAskedThroughQueries(), "package p; class Order { Status status;"
        + " void pay() { status = Status.PAID; } int a() { return status.equals(Status.NEW) ? 1 : 0; }"
        + " int b() { return Status.PAID.equals(status) ? 2 : 0; } int c() { return status == Status.SENT ? 3 : 0; } }"
        + STATUS);
    assertTrue(state.get(0).reading().orElseThrow().because().endsWith("; `OrderState` (a suggested name)"),
        state.get(0).reading().toString());
    List<Finding> kind = found(new StateAskedThroughQueries(), "package p; class Reader { final Mode mode;"
        + " Reader(Mode mode) { this.mode = mode; } int a() { return mode.isRaw() ? 1 : 0; }"
        + " int b() { return mode.isRaw() ? 2 : 0; } int c() { return mode.isRaw() ? 3 : 0; } }"
        + " interface Mode { boolean isRaw(); }");
    assertTrue(kind.get(0).reading().orElseThrow().because().endsWith("; `ReaderStrategy` (a suggested name)"),
        kind.get(0).reading().toString());
    assertFalse(kind.get(0).reading().orElseThrow().because().contains("State`"));
  }

  /** Way out: the field copied to a local before each test. Not this rule's; enum-decided-across (active) sees it. */
  @Test
  void aLocalAliasOfTheFieldFallsToEnumDecidedAcross() {
    String source = "package p; class Order { Status status; int a() { Status s = status; if (s == Status.NEW) {"
        + " return 1; } return 0; } int b() { Status s = status; return s == Status.PAID ? 2 : 0; }"
        + " int c() { Status now = this.status; while (now != Status.SENT) { return 3; } return 0; } }" + STATUS;
    assertEquals(List.of(), found(new StateAskedThroughQueries(), source));
    assertEquals(3, found(new EnumDecidedAcross(), source).size());
  }

  /**
   * Way out: every test gathered in one private method the others call. One method asks, so no rule of the state
   * sees it: an open way out, written in the record of the rule (a wrapper of one test is still the field).
   */
  @Test
  void theTestsGatheredInOnePrivateMethodAreAnOpenWayOut() {
    String source = "package p; class Order { Status status; private int rate() { if (status == Status.NEW) {"
        + " return 1; } if (status == Status.PAID) { return 2; } return 3; } int a() { return rate() + 1; }"
        + " int b() { return rate() * 2; } int c() { return rate() - 3; } }" + STATUS;
    assertEquals(List.of(), found(new StateAskedThroughQueries(), source));
    assertEquals(List.of(), found(new EnumDecidedAcross(), source));
  }
}
