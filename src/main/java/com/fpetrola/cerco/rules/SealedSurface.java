package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Bookkeeping;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.FoundHarvest;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.SignedOnly;
import com.fpetrola.cerco.project.Project;
import com.fpetrola.cerco.surface.Adoption;
import com.fpetrola.cerco.surface.Member;
import com.fpetrola.cerco.surface.ModulePath;
import com.fpetrola.cerco.surface.Offered;
import com.fpetrola.cerco.surface.Reach;
import com.fpetrola.cerco.surface.Seal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every member a module offers that its seal lacks: the design grew without a person's signature. A run that fed
 * every file of the project, and only such a run, also seals a project that never was, and drops from the seal what the code no longer offers.
 * Its findings are never frozen nor exempted: the way out is to take the member back or to have it signed.
 */
public final class SealedSurface extends CardedRule {
  /** Its id: only its findings are surface a person can sign into the seal. */
  public static final String ID = "sealed-surface";
  private final Seal seal;
  private final Reach reach;

  public SealedSurface(Seal seal, Reach reach) {
    super(said(reach));
    this.seal = seal;
    this.reach = reach;
  }

  /** What the rule says of itself, at this reach. */
  private static RuleCard said(Reach reach) {
    return new RuleCard(ID,
        "design is agreed before it is built: what one object can ask of another was signed by a person",
        "a type or member that others can use (" + reach.word() + ") and that the sealed surface of its module "
            + "does not have",
        "if nothing outside this type needs it, make it private; if the sealed surface already says it, use "
            + "that; if the design really lacks it, stop and propose it: a person signs it with cerco:approve");
  }

  /** Its way out is a person's signature, not a baseline: nothing of it is frozen or exempted. */
  @Override
  public Bookkeeping bookkeeping() {
    return new SignedOnly();
  }

  @Override
  public Inspection inspection(Project project) {
    return new CollectingRun<Map<ModulePath, List<Member>>>(new LinkedHashMap<>(), (file, offered) ->
        offered.computeIfAbsent(ModulePath.ofFile(file.name()), k -> new ArrayList<>()).addAll(
            new Offered(file).members().stream().filter(member -> member.within(reach)).toList()),
        (use, offered) -> { }, offered -> new FoundHarvest(unsigned(offered, project)));
  }

  /**
   * What each module offers that the seal lacks; a run that saw every file first seals what was never sealed and
   * drops from the seal what is offered no more.
   */
  private List<Finding> unsigned(Map<ModulePath, List<Member>> offered, Project project) {
    if (project.sawEveryFile()) {
      seal.adoption().ifPresent(adoption -> adopt(adoption, offered));
      offered.forEach(seal::shrink);
    }
    List<Finding> found = new ArrayList<>();
    offered.forEach((module, members) -> seal.unsigned(module, members).forEach(member -> found.add(
        member.finding(id(), member.signature() + " is not in the sealed surface of " + module.shown()))));
    return found;
  }

  /** Seals every module as it stands; a project with nothing to offer is sealed empty, as the project. */
  private void adopt(Adoption adoption, Map<ModulePath, List<Member>> offered) {
    if (offered.isEmpty()) {
      adoption.adopt(ModulePath.ROOT, List.of());
    }
    offered.forEach(adoption::adopt);
  }
}
