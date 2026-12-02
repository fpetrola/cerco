package com.fpetrola.cerco.hooks;

/**
 * One of the goals Claude Code's hooks run {@link HookMain} with: the name the installed settings call it by, and its
 * answer to the hook's input, as the exit code the hook ends with.
 */
interface HookGoal {

  String name();

  int answer(String input);
}
