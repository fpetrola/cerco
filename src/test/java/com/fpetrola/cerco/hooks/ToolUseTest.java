package com.fpetrola.cerco.hooks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ToolUseTest {

  private ToolUse use(String tool, String command, String filePath) {
    return new HookInput("PostToolUse", tool, command, filePath, false).use();
  }

  @Test
  void theShellIsJudgedByWhatItsCommandWrites() {
    assertEquals(new BashUse("sed -i s/a/b/ A.java"), use("Bash", "sed -i s/a/b/ A.java", ""));
    assertTrue(use("Bash", "sed -i s/a/b/ A.java", "").mayChangeJava());
    assertFalse(use("Bash", "cat A.java", "/x/A.java").mayChangeJava());
  }

  @Test
  void anyOtherToolIsJudgedByTheFileItTouched() {
    assertEquals(new FileUse("/x/A.java"), use("Edit", "rm x", "/x/A.java"));
    assertTrue(use("Write", "", "/x/A.java").mayChangeJava());
    assertFalse(use("Edit", "rm x", "/x/README.md").mayChangeJava());
    assertFalse(use("", "", "/x/A.kt").mayChangeJava());
  }

  @Test
  void noInputAtAllMayHaveChangedAnything() {
    assertTrue(HookInput.parse("").use().mayChangeJava());
    assertTrue(HookInput.parse("{}").use().mayChangeJava());
    assertTrue(HookInput.parse("{\"stop_hook_active\":true}").use().mayChangeJava());
  }
}
