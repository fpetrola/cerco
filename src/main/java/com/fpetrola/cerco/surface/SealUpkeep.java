package com.fpetrola.cerco.surface;

import com.fpetrola.cerco.model.Aftermath;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What a run that read every file does to the seal once the run is judged: a project that was never sealed is sealed
 * as it stands (one with nothing to offer, empty, as the project), and every module's seal drops what the code offers
 * no more. The rule that reads the seal hands the run what was offered as an {@link Aftermath}; the run follows it
 * after its ledgers, so judging writes nothing.
 */
public final class SealUpkeep {
  private final Seal seal;

  public SealUpkeep(Seal seal) {
    this.seal = seal;
  }

  /** What keeping these offers comes to, to be followed when the run that offered them is judged. */
  public Aftermath after(Map<ModulePath, List<Member>> offered) {
    Map<ModulePath, List<Member>> kept = new LinkedHashMap<>(offered);
    return () -> keep(kept);
  }

  /** Seals what was never sealed and drops what is offered no more. */
  public void keep(Map<ModulePath, List<Member>> offered) {
    seal.adoption().ifPresent(adoption -> adopt(adoption, offered));
    offered.forEach(seal::shrink);
  }

  private void adopt(Adoption adoption, Map<ModulePath, List<Member>> offered) {
    if (offered.isEmpty()) {
      adoption.adopt(ModulePath.ROOT, List.of());
    }
    offered.forEach(adoption::adopt);
  }
}
