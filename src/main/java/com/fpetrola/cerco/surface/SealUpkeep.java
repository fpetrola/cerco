package com.fpetrola.cerco.surface;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What a run that read every file does to the seal, told while the run is judged and done after it: a project that
 * was never sealed is sealed as it stands (one with nothing to offer, empty, as the project), and every module's seal
 * drops what the code offers no more. The rule that reads the seal only tells it what was offered; the engine keeps
 * it, so judging writes nothing.
 */
public final class SealUpkeep {
  private final Seal seal;
  private final List<Map<ModulePath, List<Member>>> told = new ArrayList<>();

  public SealUpkeep(Seal seal) {
    this.seal = seal;
  }

  /** What each module offered in a run that read every file, to be kept when the run is done. */
  public void offered(Map<ModulePath, List<Member>> offered) {
    told.add(new LinkedHashMap<>(offered));
  }

  /** Seals what was never sealed and drops what is offered no more, for what was told since the last time. */
  public void keep() {
    told.forEach(offered -> {
      seal.adoption().ifPresent(adoption -> adopt(adoption, offered));
      offered.forEach(seal::shrink);
    });
    told.clear();
  }

  private void adopt(Adoption adoption, Map<ModulePath, List<Member>> offered) {
    if (offered.isEmpty()) {
      adoption.adopt(ModulePath.ROOT, List.of());
    }
    offered.forEach(adoption::adopt);
  }
}
