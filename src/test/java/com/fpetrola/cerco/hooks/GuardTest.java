package com.fpetrola.cerco.hooks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class GuardTest {
  private final Guard guard = new Guard();

  private Decision decide(String command) {
    return guard.decide(new HookInput("PreToolUse", "Bash", command, "", false));
  }

  @Test
  void readingTheGateFilesIsFine() {
    assertFalse(decide("cat .cerco/baseline/no-switch.txt | head").denied());
    assertFalse(decide("cat pom.xml .claude/settings.json .cerco/baseline/frozen").denied());
    assertFalse(decide("git diff fd3860a HEAD --stat -- .cerco .claude").denied());
    assertFalse(decide("ls -la .claude/settings.json").denied());
    assertFalse(decide("ls -la .cerco .cerco/baseline && wc -l .cerco/baseline/* 2>/dev/null").denied());
    assertFalse(decide("find .cerco -type f | sort").denied());
    assertFalse(decide("git commit -m 'freeze .cerco/baseline\n\nCo-Authored-By: X <x@example.com>'").denied());
    assertFalse(decide("mvn -q -B -o com.github.fpetrola:cerco:install-hooks && cat .claude/settings.json")
        .denied());
    assertFalse(decide("mvn -q verify").denied());
    assertFalse(decide("rm -rf target && cat .cerco/baseline/frozen").denied());
    assertFalse(decide("").denied());
  }

  @Test
  void writingTheGateFilesIsRefused() {
    assertTrue(decide("rm -rf .cerco/sealed/baseline").denied());
    assertTrue(decide("echo '' > .cerco/sealed/exemptions.yaml").denied());
    assertTrue(decide("echo x 2> .cerco/sealed/approved").denied());
    assertTrue(decide("cat <<EOF >> .cerco/sealed/exemptions.yaml\nfoo\nEOF").denied());
    assertTrue(decide("cd x && sed -i 's/a/b/' .cerco/sealed/approved").denied());
    assertTrue(decide("git checkout -- .cerco/sealed/baseline/frozen").denied());
    assertTrue(decide("python3 -c \"open('.cerco/sealed/approved','w')\"").denied());
    assertTrue(decide("jq '.hooks={}' .claude/settings.json > tmp && mv tmp .claude/settings.json").denied());
    assertTrue(decide("cd .cerco/sealed && rm -f approved").denied());
    assertTrue(decide("find .cerco -name '*.txt' -delete").denied());
    assertTrue(decide("FOO=1 sudo rm .cerco/sealed/approved").denied());
    assertTrue(decide("find .cerco -name '*.txt' | xargs rm").denied());
    assertTrue(decide("ls .cerco/sealed/baseline | xargs -I{} rm .cerco/sealed/baseline/{}").denied());
    assertTrue(decide("rm -rf .cerco").denied());
    assertTrue(decide("mv .cerco/ /tmp/x").denied());
    assertTrue(decide("cd .cerco && rm -rf sealed").denied());
  }

  @Test
  void sedWithABackupSuffixStillEditsInPlace() {
    Decision plain = decide("sed -i 's/x/y/' .cerco/sealed/baseline/foo.txt");
    assertTrue(plain.denied());
    for (String command : List.of("sed -i.bak 's/x/y/' .cerco/sealed/baseline/foo.txt",
        "sed -i'' 's/x/y/' .cerco/sealed/baseline/foo.txt", "sed -ni.bak 's/x/y/' .cerco/sealed/baseline/foo.txt",
        "sed --in-place=.bak 's/x/y/' .cerco/sealed/baseline/foo.txt",
        "perl -pi.bak -e 's/x/y/' .cerco/sealed/baseline/foo.txt")) {
      assertEquals(plain, decide(command), command);
    }
    assertFalse(decide("sed 's/x/y/' .cerco/sealed/baseline/foo.txt").denied());
    assertFalse(decide("sed -n 's/x/y/p' .cerco/sealed/baseline/foo.txt").denied());
  }

  @Test
  void theAgentWritesItsAutopsiesAndProposalBesideTheSealedPart() {
    assertFalse(decide("rm .cerco/autopsies/pending/2026-11-17-no-switch.md").denied());
    assertFalse(decide("echo x > .cerco/surface/pending/proposal.md").denied());
    assertFalse(decide("mkdir -p .cerco/autopsies/pending").denied());
  }

  @Test
  void switchingTheGateOffIsRefused() {
    Decision decision = decide("mvn -Dcerco.skip=true verify");
    assertTrue(decision.denied());
    assertTrue(decision.reason().contains("not optional"));
    assertTrue(decision.toHookJson().contains("\"permissionDecision\":\"deny\""));
    assertFalse(decide("grep -n 'cerco.skip' README.md").denied());
  }

  @Test
  void theShellIsReadLikeAShell() {
    ShellCommand shell = new ShellCommand("cat a.txt 2>/dev/null | tee out.log; echo \"x > y\" >> log");
    assertTrue(shell.writesTo("log"));
    assertTrue(shell.writesTo("out.log"));
    assertFalse(shell.writesTo("y"));
    assertTrue(shell.mentions("a.txt"));
    assertTrue(shell.writesAnything());
    assertFalse(new ShellCommand("ls -la && git status").writesAnything());
    assertFalse(new ShellCommand("mvn -q -o compile 2>&1 | tail -5").writesAnything());
    assertTrue(new ShellCommand("cat > X.java <<'EOF'\nclass X {}\nEOF").writesAnything());
    assertTrue(new ShellCommand("python3 fix.py").writesAnything());
  }

  @Test
  void eachWayOfWritingIsToldApart() {
    List<String> writing = List.of("rm x", "mv a b", "cp a b", "tee x", "truncate -s0 x", "install a b",
        "rsync a b", "ln -s a b", "chmod +x a", "chown u a", "touch a", "dd if=a of=b", "shred a", "unlink a",
        "rmdir d", "mkdir d", "patch -p1", "python fix.py", "python3 fix.py", "ruby x.rb", "node x.js",
        "perl x.pl", "php x.php", "sh x.sh", "bash x.sh", "zsh x.sh", "eval x", "jq . a", "yq . a", "sqlite3 db",
        "sed -i s/a/b/ x", "sed -ni s/a/b/ x", "sed --in-place s/a/b/ x",
        "sed --in-place=.bak s/a/b/ x", "sed -i.bak s/a/b/ x", "sed -ni.bak s/a/b/ x", "perl -pi -e s/a/b/ x", "git checkout x", "git restore x", "git rm x",
        "git clean -fd", "git stash", "git reset --hard", "git update-index x", "git mv a b", "git apply p",
        "git revert h", "git switch b", "git --no-pager checkout x", "find . -delete", "find . -exec rm {} ;",
        "find . -execdir rm {} ;", "find . -ok rm {} ;", "find . -okdir rm {} ;", "xargs rm", "xargs -0 mv -t d",
        "sudo rm x", "command rm x", "exec rm x", "nohup rm x", "time rm x", "A=1 B=2 rm x", "sudo A=1 rm x",
        "echo x > y", "cat a 2> b");
    List<String> reading = List.of("sed s/a/b/ x", "sed -n p x", "git status", "git log -i", "git diff",
        "git -C dir checkout x", "find . -name x", "xargs grep x", "xargs echo", "cat x", "ls", "echo rm",
        "grep -i x y", "A=1", "sudo", "", "mvn -q verify 2>&1", "cat a 2>&1");
    assertEquals(List.of(), writing.stream().filter(line -> !new ShellCommand(line).writesAnything()).toList());
    assertEquals(List.of(), reading.stream().filter(line -> new ShellCommand(line).writesAnything()).toList());
  }

  @Test
  void onlyAnXargsWithAWriterWritesWhatItIsFed() {
    assertTrue(decide("find .cerco | xargs -n1 mv -t /tmp").denied());
    assertFalse(decide("find .cerco | xargs grep x").denied());
    assertTrue(decide("ls .cerco/sealed | xargs chmod +w").denied());
  }

  @Test
  void anEditIsNotTheGuardsToStop() {
    assertFalse(guard.decide(new HookInput("PreToolUse", "Edit", "", ".cerco/sealed/approved", false)).denied());
    assertFalse(guard.decide(HookInput.parse("")).denied());
  }
}
