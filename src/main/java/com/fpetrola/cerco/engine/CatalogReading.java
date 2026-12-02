package com.fpetrola.cerco.engine;

import com.fpetrola.cerco.baseline.BaselineStore;
import com.fpetrola.cerco.rules.RuleCatalog;

/** A text about the rules of a workspace and what its baseline froze of each, handed both by the workspace. */
public interface CatalogReading {

  String render(RuleCatalog rules, BaselineStore baseline);
}
