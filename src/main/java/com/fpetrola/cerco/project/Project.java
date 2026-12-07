package com.fpetrola.cerco.project;

import com.fpetrola.cerco.model.ParsedFile;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * What the gated project declares, learnt file by file: its types by simple name, with their supertypes, members and
 * module. A rule asks it when it concludes, which is when a run has fed every file; before that the project knows
 * only the files fed so far, and outside a full run only the files of that run, so it says whether it is whole.
 * Two types with one simple name are one to it: the first declared answers.
 */
public final class Project {
  private final List<Declared> everyone = new ArrayList<>();
  private final Map<String, Named> names = new HashMap<>();

  /** What goes by one simple name: the types declared with it, and the project types right below it. */
  private record Named(List<Declared> declared, Set<String> below) {
    Named() {
      this(new ArrayList<>(), new TreeSet<>());
    }
  }
  private boolean whole;
  private boolean recalled;

  /** What a file declares; when the project came from an earlier run, in place of what that file declared then. */
  public void learn(ParsedFile file) {
    if (recalled) {
      forget(file.name());
    }
    file.unit().ifPresent(unit -> new Declarations(file.name()).visit(unit, this::declare));
  }

  /** What an earlier whole run learnt, taken as the whole project except for the files learnt again after it. */
  public void recall(List<Declared> remembered) {
    remembered.forEach(this::declare);
    recalled = true;
    whole = true;
  }

  /** Everything the project declares, for a later run to recall. */
  public List<Declared> everything() {
    return List.copyOf(everyone);
  }

  private void forget(String file) {
    List<Declared> kept = everyone.stream().filter(type -> !type.file().equals(file)).toList();
    everyone.clear();
    names.clear();
    kept.forEach(this::declare);
  }

  private void declare(Declared type) {
    everyone.add(type);
    List<Declared> sharing = named(type.name()).declared();
    sharing.add(type);
    if (sharing.size() == 1) {
      type.supertypes().forEach(parent -> named(parent).below().add(type.name()));
    }
  }

  /** Every file of the project was learnt: what it does not declare is somebody else's. */
  public void markWhole() {
    whole = true;
  }

  public boolean isWhole() {
    return whole;
  }

  /**
   * Whether this run itself fed every file: whole, and not by recalling an earlier run. Only such a run may take what
   * it did not see as gone.
   */
  public boolean sawEveryFile() {
    return whole && !recalled;
  }

  private Named named(String name) {
    return names.computeIfAbsent(name, k -> new Named());
  }

  public boolean declares(String type) {
    return declared(type).isPresent();
  }

  /** Whether the type a file names is one of the project's, going by its full name when the file says it. */
  public boolean declares(TypeName type) {
    return declared(type).isPresent();
  }

  /** The project type a file means by a name, going by its full name when the file says it; the first of several. */
  public Optional<Declared> declared(TypeName type) {
    return Optional.ofNullable(names.get(type.simple())).stream().flatMap(named -> named.declared().stream())
        .filter(type::means).findFirst();
  }

  public Optional<Declared> declared(String type) {
    return Optional.ofNullable(names.get(type)).flatMap(named -> named.declared().stream().findFirst());
  }

  /**
   * The type a chain ends in, by simple name, following each member through the type that declares it or one above
   * it; nothing when a step leaves what the project declares or cannot be told.
   */
  public Optional<String> typeOf(Chain chain) {
    Optional<String> at = chain.start().filter(this::declares).map(TypeName::simple)
        .or(() -> Optional.of(chain.within()).filter(within -> chain.start().isEmpty()));
    for (String member : chain.hops()) {
      at = at.flatMap(type -> answerOf(type, member));
    }
    return at;
  }

  /**
   * The declaration a chain ends in. A chain that asks nothing ends in the type it starts from, and of several types
   * of that name the one meant is the one nested where the name is written.
   */
  public Optional<Declared> declaredAt(Chain chain) {
    Optional<Declared> start = chain.start().filter(type -> chain.hops().isEmpty()).flatMap(type -> {
      List<Declared> meant = Optional.ofNullable(names.get(type.simple())).map(Named::declared).orElse(List.of())
          .stream().filter(type::means).toList();
      String top = declared(chain.within()).map(Declared::top).orElse(chain.within());
      return meant.stream().filter(one -> one.top().equals(top)).findFirst().or(() -> meant.stream().findFirst());
    });
    return start.or(() -> typeOf(chain).flatMap(this::declared));
  }

  /** What a member of a type is declared as, looked for in the type and then in the types above it. */
  private Optional<String> answerOf(String type, String member) {
    Set<String> seen = new TreeSet<>();
    Deque<String> pending = new ArrayDeque<>(List.of(type));
    while (!pending.isEmpty()) {
      String current = pending.pop();
      Optional<Declared> declared = declared(current).filter(one -> seen.add(current));
      Optional<String> answer = declared.flatMap(one -> one.field(member).or(() -> one.answer(member)));
      if (answer.isPresent()) {
        return answer;
      }
      declared.ifPresent(one -> pending.addAll(one.supertypes()));
    }
    return Optional.empty();
  }

  /** The project types that extend or implement a type directly. */
  public Set<String> directlyBelow(String type) {
    return Optional.ofNullable(names.get(type)).map(Named::below).orElse(Set.of());
  }

  /** A type and everything below it in the project. */
  public Set<String> below(String type) {
    Set<String> found = new TreeSet<>();
    Deque<String> pending = new ArrayDeque<>(List.of(type));
    while (!pending.isEmpty()) {
      String current = pending.pop();
      if (found.add(current)) {
        pending.addAll(directlyBelow(current));
      }
    }
    return found;
  }

  /** The project types below a type that are no interface: what implements it, abstract classes included. */
  public Set<String> implementations(String type) {
    return below(type).stream().filter(one -> !one.equals(type))
        .filter(one -> declared(one).filter(Declared::isInterface).isEmpty())
        .collect(Collectors.toCollection(TreeSet::new));
  }

  /** Every operation a project type offers beyond itself, in the order the types were declared. */
  public List<Offer> signatures() {
    return everyone.stream().flatMap(type -> type.offers().stream()).toList();
  }

  /**
   * The largest hierarchy of the project a type belongs to: of the topmost project types above it, the one with the
   * most under it. A type nothing of the project is above or below is a family of one.
   */
  public Family family(String type) {
    return tops(type).stream().map(top -> new Family(top, below(top)))
        .max(Comparator.comparingInt((Family family) -> family.members().size())
            .thenComparing(Family::root, Comparator.reverseOrder()))
        .orElseGet(() -> new Family(type, Set.of(type)));
  }

  /**
   * Every visitor of the project told by its shape, with the family it visits: an interface that a member of a
   * family takes alone, with two or more operations each taking one member of that family.
   */
  public List<Visited> visited() {
    return everyone.stream().flatMap(visitor -> visitor.takenAlone().stream().filter(this::declares)
        .map(this::family).filter(visitor::visits).filter(family -> accepts(family, visitor)).limit(1)
        .map(family -> new Visited(visitor, family))).toList();
  }

  private boolean accepts(Family family, Declared visitor) {
    return membersOf(family).stream().anyMatch(member -> member.takenAlone().contains(visitor.name()));
  }

  /** The interfaces the project declares. */
  public List<Declared> interfaces() {
    return everyone.stream().filter(Declared::isInterface).toList();
  }

  /** The members of a family the project declares. */
  public List<Declared> membersOf(Family family) {
    return family.members().stream().map(this::declared).flatMap(Optional::stream).toList();
  }

  /** The visitors a family accepts: those any of its members declares `accept` for, by name. */
  public Set<String> visitorsOf(Family family) {
    return membersOf(family).stream().map(Declared::visitor)
        .flatMap(Optional::stream).collect(Collectors.toCollection(TreeSet::new));
  }

  /**
   * The project type nearest above a type that declares the method by that name taking that many arguments for its
   * subtypes to inherit, with that method. A supertype the project does not declare ends its branch.
   */
  public Optional<Inherited> inherited(String type, String operation, int arguments) {
    return inherited(type, declared -> declared.inheritable() && declared.is(operation, arguments));
  }

  /** The project type nearest above a type that declares a method answering to what is wanted, with that method. */
  public Optional<Inherited> inherited(String type, Predicate<Operation> wanted) {
    Set<String> seen = new TreeSet<>(List.of(type));
    Deque<String> pending = new ArrayDeque<>(declared(type).map(Declared::supertypes).orElse(List.of()));
    while (!pending.isEmpty()) {
      String above = pending.removeFirst();
      Optional<Declared> declared = declared(above).filter(one -> seen.add(above));
      Optional<Inherited> found = declared.flatMap(one -> one.operations().stream().filter(wanted).findFirst()
          .map(operation -> new Inherited(one, operation)));
      if (found.isPresent()) {
        return found;
      }
      declared.ifPresent(one -> pending.addAll(one.supertypes()));
    }
    return Optional.empty();
  }

  /** The top-level types of the project that declare a method by that name taking that many arguments. */
  public Set<String> declaring(String operation, int arguments) {
    return everyone.stream().filter(type -> type.declares(operation, arguments))
        .map(Declared::top).collect(Collectors.toCollection(TreeSet::new));
  }

  /** The enums of the project that have all those constants, by name. */
  public List<Declared> enumsWith(Set<String> constants) {
    return everyone.stream().filter(Declared::isEnum).filter(type -> type.constants().containsAll(constants))
        .sorted(Comparator.comparing(Declared::name)).toList();
  }

  /** Whether some type of the project has a field by that name. */
  public boolean declaresField(String name) {
    return everyone.stream().anyMatch(type -> type.fields().containsKey(name));
  }

  /** The topmost project types above a type; the type itself when nothing of the project is above it. */
  private Set<String> tops(String type) {
    Set<String> tops = new TreeSet<>();
    Set<String> seen = new TreeSet<>();
    Deque<String> pending = new ArrayDeque<>(List.of(type));
    while (!pending.isEmpty()) {
      String current = pending.pop();
      if (seen.add(current)) {
        List<String> above = declared(current).map(Declared::supertypes).orElse(List.of()).stream()
            .filter(this::declares).toList();
        if (above.isEmpty()) {
          tops.add(current);
        }
        pending.addAll(above);
      }
    }
    return tops;
  }
}
