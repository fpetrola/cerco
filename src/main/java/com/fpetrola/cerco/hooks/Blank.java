package com.fpetrola.cerco.hooks;

/** No input at all (a hook run by hand, or a newer Claude Code saying nothing known): anything may have changed. */
public record Blank() implements ToolUse {

  @Override
  public boolean mayChangeJava() {
    return true;
  }
}
