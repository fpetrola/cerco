package com.fpetrola.cerco.golden;

import com.fpetrola.cerco.engine.Workspace;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Layout;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.rules.CandidateCatalog;
import com.fpetrola.cerco.rules.Rule;
import com.fpetrola.cerco.rules.RuleCatalog;
import com.fpetrola.cerco.rules.SealedSurface;
import com.fpetrola.cerco.rules.UnpromisedMember;
import com.fpetrola.cerco.rules.WholeProjectTrial;
import com.fpetrola.cerco.surface.Reach;
import com.fpetrola.cerco.surface.Seal;
import com.fpetrola.cerco.surface.SealUpkeep;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * The one place that knows how the goldens build the rules and run one over a project: when the protocol of a run
 * changes (F4), only this file changes. A run is the rule over the unit as the whole project, its tests heard; with
 * the tests included they are judged too, as the engine does.
 */
final class GoldenRun {
  private final Settings settings;
  private final Reach reach;

  GoldenRun(Settings settings, Reach reach) {
    this.settings = settings;
    this.reach = reach;
  }

  /**
   * Every rule the goldens pin, in the order of the report: the active catalogue, the candidates, and the sealed
   * surface against this seal (SealedSurface first, as the catalogue has it). Nothing keeps the seal here: a rule
   * only tells its upkeep what was offered, and no finding of either depends on that keeping.
   */
  List<Rule> rules(Path seal) {
    Seal sealed = new Seal(seal);
    return Stream.of(new RuleCatalog(settings).all(), new CandidateCatalog().all(),
        List.<Rule>of(new SealedSurface(sealed, new SealUpkeep(sealed), reach), new UnpromisedMember(sealed, reach)))
        .flatMap(List::stream).toList();
  }

  /** The active rules of a project whose layout is at this root, its sealed surface included when it seals one. */
  List<Rule> active(Path root) {
    return new Workspace(new Layout(root), settings, "1.0", Clock.systemUTC()).rules().all();
  }

  List<Finding> findings(Rule rule, CorpusUnit unit) {
    List<ParsedFile> judged = settings.includeTests()
        ? Stream.concat(unit.sources().stream(), unit.tests().stream())
            .sorted(Comparator.comparing(ParsedFile::name)).toList()
        : unit.sources();
    return new WholeProjectTrial().of(rule, judged, unit.tests());
  }
}
