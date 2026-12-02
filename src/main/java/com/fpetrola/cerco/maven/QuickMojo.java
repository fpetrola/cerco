package com.fpetrola.cerco.maven;

import com.fpetrola.cerco.engine.Scope;
import com.fpetrola.cerco.io.StdinText;
import com.fpetrola.cerco.io.Terminal;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.Mojo;

/**
 * The file just edited, or the files git sees as changed (after a shell command that wrote, or for a person at a
 * terminal): the per-file rules only, fast enough to run after every edit. The hook's JSON arrives on stdin.
 */
@Mojo(name = "quick", aggregator = true, threadSafe = true)
public final class QuickMojo extends AbstractCercoMojo {

  @Override
  protected void run() throws MojoFailureException {
    context().guard().requirePresent();
    ChangeLookup lookup = new ChangeLookup(new GitTree(context().root()));
    List<Path> changed = new Terminal().interactive() ? lookup.byGit()
        : lookup.fromHook(new StdinText(System.in).text());
    Optional<Scope> scope = context().scopes().touched(changed);
    if (scope.isEmpty()) {
      getLog().info("cerco: nothing to check");
      return;
    }
    gate(scope.get());
  }
}
