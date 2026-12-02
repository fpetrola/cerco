package com.fpetrola.cerco.approval;

/** Approval ended without a signature, and why: what the goal that asked for it fails with, word for word. */
public final class ApprovalRefused extends Exception {
  private static final long serialVersionUID = 1L;

  public ApprovalRefused(String message) {
    super(message);
  }

  public ApprovalRefused(String message, Throwable cause) {
    super(message, cause);
  }
}
