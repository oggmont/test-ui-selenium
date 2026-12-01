package com.oggmont.runlist.uitests.support.tags;

/** Names for JUnit {@code @ResourceLock}: cases holding the same lock never run at the same time. */
public final class Locks {

    /** The production image's nginx rate-limits auth per IP; its cases run one at a time. */
    public static final String PROD_IMAGE = "runlist.prod-image";

    private Locks() {
    }
}
