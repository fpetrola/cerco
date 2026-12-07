package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Frozen;
import com.fpetrola.cerco.model.LedgerShelf;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.surface.Reach;
import com.fpetrola.cerco.surface.Seal;
import com.fpetrola.cerco.surface.SealUpkeep;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** The catalogue: every rule the gate knows, in the order it reports them, minus the ones a project switched off. */
public final class RuleCatalog {
  private final CandidateCatalog candidates = new CandidateCatalog();
  private final Settings settings;
  private final List<Rule> signedSurface;
  private final Frozen frozen;

  /** The catalogue with nothing sealed and nothing frozen: what a survey or a test measures. */
  public RuleCatalog(Settings settings) {
    this(settings, Frozen.NOTHING, List.of());
  }

  /**
   * The catalogue of a project: what its baseline froze, and its sealed surface when its configuration seals one,
   * read from that seal and kept by that upkeep.
   */
  public RuleCatalog(Settings settings, Frozen frozen, Seal seal, SealUpkeep upkeep) {
    this(settings, frozen, settings.sealedSurface().flatMap(Reach::from).stream()
        .flatMap(reach -> surface(seal, upkeep, reach).stream()).toList());
  }

  private RuleCatalog(Settings settings, Frozen frozen, List<Rule> signedSurface) {
    this.settings = settings;
    this.frozen = frozen;
    this.signedSurface = signedSurface;
  }

  /** With the surface sealed, what a module offers is signed, and what a class offers is promised by interfaces. */
  private static List<Rule> surface(Seal seal, SealUpkeep upkeep, Reach reach) {
    // SealedSurface reports first: the engine keeps the seal (adopts what was never sealed, drops what is offered no
    // more) after every rule is judged, and neither rule's findings depend on that keeping.
    return List.of(new SealedSurface(seal, upkeep, reach), new UnpromisedMember(seal, reach));
  }

  public List<Rule> all() {
    return every().stream().filter(rule -> !settings.disabledRules().contains(rule.id())).toList();
  }

  /** The rules a change to one file can only move findings of in that file: the ones a single edit is run on. */
  public List<Rule> perFile() {
    return all().stream().filter(Rule::perFile).toList();
  }

  /** The ids of the rules whose findings depend on the whole project. */
  public Set<String> projectWide() {
    return all().stream().filter(rule -> !rule.perFile()).map(Rule::id).collect(Collectors.toSet());
  }

  /** The rules whose findings the baseline on that shelf keeps: what a freeze runs. */
  public List<Rule> baselined(LedgerShelf shelf) {
    return all().stream().filter(rule -> rule.ledgerIn(shelf).keeps()).toList();
  }

  /** What each active rule says of itself, by its id. */
  public Map<String, RuleCard> cards() {
    return all().stream().collect(Collectors.toMap(Rule::id, Rule::card));
  }

  /** Every active rule as `cerco:explain` lists it, in report order, with how much of each the baseline froze. */
  public String explained(LedgerShelf shelf) {
    return all().stream().map(rule -> rule.card().explained(rule.ledgerIn(shelf).frozenCount()))
        .collect(Collectors.joining());
  }

  /** The rules to measure: those named, every one when `all` is named, the candidates when none is. */
  public List<Rule> toSurvey(List<String> named) {
    return named.isEmpty() ? candidates.all() : Stream.concat(all().stream()
        .filter(rule -> named.contains(rule.id()) || named.contains("all")), candidates.named(named).stream()).toList();
  }

  public Set<String> ids() {
    return all().stream().map(Rule::id).collect(Collectors.toSet());
  }

  /** Every rule this cerco has, switched off or not, candidates included: a rule an autopsy asked for is owed no more. */
  public Set<String> known() {
    return Stream.concat(every().stream().map(Rule::card).flatMap(RuleCard::answers), candidates.answers())
        .collect(Collectors.toSet());
  }

  private List<Rule> every() {
    return Stream.of(first(), fromThePlanOfModelSmells(), fromTheGrammar(), fromTheModel(),
        signedSurface).flatMap(List::stream).toList();
  }

  /** The rules cerco started with and those its autopsies asked for. */
  private List<Rule> first() {
    return List.of(
        new Unparseable(),
        new PackageCycles(),
        new MutableStaticField(),
        new PublicMutableField(),
        new InstanceOfDispatch(),
        new TypeCodeDispatch(),
        new CastDispatch(),
        new TypeKeyedMap(),
        new SwitchDispatch(),
        new ConditionalChain(),
        new NonPrivateStaticMethod(settings.factoryPrefixes()),
        new UtilityClassName(settings.utilitySuffixes()),
        new ConstantHolder(),
        new SwallowedException(),
        new IgnoredResult(),
        new NullReturn(),
        new SuppressedWarning(),
        new RepeatedStatements(),
        new ClonedMethod(),
        new FlagDrivenFromOutside(),
        new AskThenTell(),
        new PropertyShuffle(),
        new NotifiedByCaller(),
        new BorrowedMode(),
        new RefilteredByType(),
        new KeyHoldsValue(),
        new EnumDecidedOutside(),
        new FileLength(settings.fileCeiling()),
        new MethodLength(settings.methodCeiling()));
  }

  /** The rules that were candidates of the plan of model smells, measured and then adopted. */
  private List<Rule> fromThePlanOfModelSmells() {
    return List.of(new FlagArgument(), new MapsKeyedAlike(), new NamedByText(), new HandedOutWhole(),
        new AbsenceAsState(), new ReachedThrough(), new WalkedFromOutside(), new EnumDecidedAcross(),
        new KeptTogether(), new DataWithoutBehaviour(), new StateAskedAcrossMethods(),
        new ConditionRepeated(), new VisitorHandedParts(), new AcceptedManyWays(),
        new PluralName(frozen), new KeptByIndex());
  }

  /** The rules of the first step of the OOP grammar, measured as candidates in 0.36.0 and adopted in 0.37.0. */
  private List<Rule> fromTheGrammar() {
    return List.of(new MethodStatements(), new MethodParameters(), new MethodDecisions(), new MethodNesting(),
        new TypeFields(), new TypeMethods(), new OverriddenToNothing(), new RefusedInTheRoot(), new OptionalAsked(),
        new OptionalToNull(), new StateWithoutBehaviour());
  }

  /** The rules of the second step of the OOP grammar, measured as candidates in 0.38.0 and adopted in 0.39.0. */
  private List<Rule> fromTheModel() {
    return List.of(new FamilyAskedHasOperation(), new TotalVisitor());
  }
}
