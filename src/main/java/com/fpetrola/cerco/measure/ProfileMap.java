package com.fpetrola.cerco.measure;

import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.project.Project;
import com.fpetrola.cerco.surface.ModulePath;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The mirror of every module of a project, fed one file at a time like a rule: what each file of main measures, kept
 * with no tree, told per module at the end with the whole project to ask what a method redefines.
 */
public final class ProfileMap {
  private final Map<ModulePath, ModuleMirror> modules = new HashMap<>();
  private final StaticEntrance entrance;

  /** A mirror that tells which static methods pass only by these prefixes of factory names. */
  public ProfileMap(List<String> prefixes) {
    this.entrance = new StaticEntrance(prefixes);
  }

  public void visit(ModulePath module, ParsedFile file) {
    file.unit().ifPresent(unit -> mirror(module).take(unit));
  }

  private ModuleMirror mirror(ModulePath module) {
    return modules.computeIfAbsent(module, k -> new ModuleMirror(entrance));
  }

  /** The profile of a module; the chain of extends goes through every module mirrored. */
  public Profile of(ModulePath module, Project project) {
    Map<String, Optional<String>> extended = new HashMap<>();
    modules.values().forEach(each -> each.extendsInto(extended));
    return mirror(module).profile(project, extended);
  }
}
