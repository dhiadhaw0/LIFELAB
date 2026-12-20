package com.lifelab.inspire.model;

/** A challenge is never "failed": it can be let go, and picked up again. COMPLETED is reached by doing every day. */
public enum ChallengeStatus {
    ACTIVE, COMPLETED, LET_GO
}
