package com.fpetrola.cerco.maven;

import com.fpetrola.cerco.approval.ApprovalRefused;
import com.fpetrola.cerco.approval.ApprovalSession;
import com.fpetrola.cerco.io.Terminal;
import java.util.Optional;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.Mojo;

/**
 * A person signs at a terminal what only a person can ({@link ApprovalSession}); an agent's shell has none, which is
 * the point. The person is GIT_AUTHOR_NAME, else user.name; the day is today's.
 */
@Mojo(name = "approve", aggregator = true)
public final class ApproveMojo extends AbstractCercoMojo {

  @Override
  protected void run() throws MojoFailureException {
    if (!new Terminal().interactive()) {
      throw new MojoFailureException("cerco: approval needs a person at a terminal. This shell has none, so this is "
          + "not the place: fix the findings, and if an exemption is really warranted, ask a human to run "
          + "`mvn cerco:approve` themselves.");
    }
    String approver = Optional.ofNullable(System.getenv("GIT_AUTHOR_NAME")).orElse(System.getProperty("user.name",
        "someone"));
    try {
      new ApprovalSession(context().workspace(), context().layout(), context().clock())
          .approve(() -> context().scopes().whole(), new ConsoleBallot(System.console()), approver);
    } catch (ApprovalRefused refused) {
      throw new MojoFailureException(refused.getMessage(), refused.getCause());
    }
  }
}
