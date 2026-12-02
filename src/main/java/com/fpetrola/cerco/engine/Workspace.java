package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.autopsy.AutopsyDesk;
import com.fpetrola.cerco.baseline.BaselineStore;
import com.fpetrola.cerco.exemptions.ExemptionsFile;
import com.fpetrola.cerco.model.Layout;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.project.Recall;
import com.fpetrola.cerco.rules.RuleCatalog;
import com.fpetrola.cerco.surface.Proposal;
import com.fpetrola.cerco.surface.Seal;
import com.fpetrola.cerco.surface.SealUpkeep;
import java.time.Clock;
import java.util.List;
import java.util.Map;

/**
 * Everything cerco works with over one root, built once from where its files are, the project's settings, its
 * version and a clock: the baseline, the catalogue of rules (told what the baseline froze and what the seal holds),
 * the exemptions and their signature, the autopsies, the witness, the seal and its proposal, and the engine, which is
 * handed its steps made of these instead of making them. A goal asks this for the one it needs.
 */
public final class Workspace {
  private final BaselineStore store;
  private final RuleCatalog rules;
  private final Signing signing;
  private final AutopsyDesk autopsies;
  private final Witness witness;
  private final Seal seal;
  private final Proposal proposal;
  private final Engine engine;

  public Workspace(Layout layout, Settings settings, String projectVersion, Clock clock) {
    this.store = new BaselineStore(layout.baseline());
    this.seal = new Seal(layout.seal());
    this.rules = new RuleCatalog(settings, store, seal, new SealUpkeep(seal));
    this.signing = new Signing(new ExemptionsFile(layout.exemptions(), rules.ids(), settings.maxExemptions()),
        layout.approved(), settings);
    this.autopsies = new AutopsyDesk(layout, rules.ids(), store);
    this.witness = new Witness(store, rules);
    this.proposal = new Proposal(layout, seal);
    this.engine = new Engine(new Reading(rules, new Adoption(store), new Recall(layout.recall())),
        new Ledgering(rules, store, witness, layout.root(), clock), new ExemptionStep(signing, projectVersion, clock),
        new AutopsyDebt(settings, rules, store, autopsies, clock), new SurfaceProposalStep(proposal),
        new Witnessing(witness, store));
  }

  /** The gate over this root. */
  public Engine engine() {
    return engine;
  }

  /** Whether the project was frozen: a baseline exists. */
  public boolean frozen() {
    return store.exists();
  }

  /** What a reading of the rules says of them and of what the baseline froze of each. */
  public String explained(CatalogReading reading) {
    return reading.render(rules, store);
  }

  public RuleCatalog rules() {
    return rules;
  }

  /** The exemptions and the signature over them and the configuration. */
  public Signing signing() {
    return signing;
  }

  public AutopsyDesk autopsies() {
    return autopsies;
  }

  /** Per rule, how many filed autopsies named each missing model: what the report tells beside a rule. */
  public Map<String, Map<String, Long>> modelsByRule() {
    return autopsies.modelsByRule();
  }

  public Witness witness() {
    return witness;
  }

  /** What left the seal since a person last signed it. */
  public List<String> droppedFromSeal() {
    return seal.dropped();
  }

  public Proposal proposal() {
    return proposal;
  }
}
