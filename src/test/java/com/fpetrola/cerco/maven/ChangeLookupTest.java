package com.fpetrola.cerco.maven;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The files a quick run looks at when a hook calls it: the one the edit names, else what git sees changed. */
class ChangeLookupTest {

  @Test
  void theFileAnEditNamesIsTheOneLookedAt(@TempDir Path root) {
    assertEquals(List.of(Path.of("/w/src/A.java")), new ChangeLookup(new GitTree(root))
        .fromHook("{\"tool_name\":\"Edit\",\"tool_input\":{\"file_path\":\"/w/src/A.java\"}}"));
  }

  @Test
  void withoutAFileGitSaysWhatChanged(@TempDir Path root) {
    ChangeLookup lookup = new ChangeLookup(new GitTree(root));
    assertEquals(List.of(), lookup.fromHook(""));
    assertEquals(List.of(), lookup.fromHook("  \n"));
    assertEquals(List.of(), lookup.fromHook("{\"tool_name\":\"Bash\",\"tool_input\":{\"command\":\"ls\"}}"));
  }
}
