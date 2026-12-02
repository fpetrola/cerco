package com.fpetrola.cerco.hooks;

/** Any non-shell tool, judged by its file path (an Edit, a Write, a Read…): only a .java file concerns the gate. */
public record FileUse(String filePath) implements ToolUse {

  @Override
  public boolean mayChangeJava() {
    return filePath.endsWith(".java");
  }
}
