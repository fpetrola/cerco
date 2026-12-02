package com.fpetrola.cerco.surface;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A module as the seal and the proposal name it; the project itself is the root module. */
class ModulePathTest {

  @Test
  void theRootIsTheProjectAndItsFileIsRoot() {
    assertEquals(ModulePath.ROOT, ModulePath.ofFile("src/main/java/p/A.java"));
    assertEquals("the project", ModulePath.ROOT.shown());
    assertEquals("_root", ModulePath.ROOT.fileName());
    assertEquals(ModulePath.ROOT, ModulePath.fromShown("the project"));
  }

  @Test
  void aNamedModuleIsItsPath() {
    ModulePath core = ModulePath.ofFile("lib/core/src/main/java/r/Core.java");
    assertEquals("lib/core", core.path());
    assertEquals("lib/core", core.shown());
    assertEquals("lib.core", core.fileName());
    assertEquals(core, ModulePath.fromShown("lib/core"));
  }

  @Test
  void modulesSortByPathTheRootFirst() {
    assertTrue(ModulePath.ROOT.compareTo(new ModulePath("a")) < 0);
  }
}
