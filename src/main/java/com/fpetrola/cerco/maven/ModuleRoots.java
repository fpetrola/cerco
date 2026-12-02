package com.fpetrola.cerco.maven;

import java.nio.file.Path;
import java.util.List;
import org.apache.maven.project.MavenProject;

/** One module of the reactor as cerco reads it: its name, where it is, and its source and test roots. */
record ModuleRoots(String name, Path basedir, List<Path> sources, List<Path> tests) {

  static ModuleRoots of(MavenProject module) {
    return new ModuleRoots(module.getArtifactId(), module.getBasedir().toPath().toAbsolutePath(),
        module.getCompileSourceRoots().stream().map(Path::of).toList(),
        module.getTestCompileSourceRoots().stream().map(Path::of).toList());
  }
}
