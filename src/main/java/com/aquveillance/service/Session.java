package com.aquveillance.service;

import com.aquveillance.exceptions.AccessDeniedException;
import com.aquveillance.model.Permission;
import com.aquveillance.model.User;

/** Holds the signed-in user and answers "is this allowed?". */
public final class Session {
    private static User current;

    private Session() { }

    public static synchronized void start(User user) { current = user; }
    public static synchronized void end() { current = null; }
    public static synchronized User getUser() { return current; }
    public static synchronized boolean isSignedIn() { return current != null; }

    public static synchronized boolean can(Permission p) { return current != null && current.can(p); }

    /** Server-side style check used before every sensitive action (hiding a button is not enough). */
    public static synchronized void require(Permission p) throws AccessDeniedException {
        if (!can(p)) {
            String who = current == null ? "Nobody is signed in" : "Your role (" + current.getRole() + ")";
            throw new AccessDeniedException(who + " is not allowed to do this.");
        }
    }
}
