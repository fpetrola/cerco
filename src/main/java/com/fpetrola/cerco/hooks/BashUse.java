package com.fpetrola.cerco.hooks;

/**
 * A shell command: it may have changed the sources when it wrote something (a heredoc, an interpreter, an in-place
 * sed), since git then sees what the editor did not.
 */
public record BashUse(String command) implements ToolUse {

  @Override
  public boolean mayChangeJava() {
    return new ShellCommand(command).writesAnything();
  }
}
