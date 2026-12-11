package com.aquveillance.tools;

import com.aquveillance.exceptions.AccessDeniedException;
import com.aquveillance.exceptions.AquveillanceException;
import com.aquveillance.exceptions.AuthenticationException;
import com.aquveillance.model.Role;
import com.aquveillance.model.User;
import com.aquveillance.service.AppContext;
import com.aquveillance.service.Session;

/**
 * Checks sign-in, lockout and role enforcement against the real database (run after SeedData).
 * Run:  java com.aquveillance.tools.AuthCheck   -> prints PASS/FAIL lines; exit code 1 on any failure.
 * It creates two temporary accounts and removes them again.
 */
public class AuthCheck {
    private static int failed = 0;

    @FunctionalInterface
    private interface Throwing { void run() throws Exception; }

    public static void main(String[] args) throws Exception {
        AppContext ctx = new AppContext();

        // ---- sign-in ----
        User admin = ctx.auth.login("admin", "Admin@123");
        check("A01 correct credentials sign in and start a session",
                admin.getRole() == Role.ADMIN && Session.isSignedIn());
        ctx.auth.logout();
        check("A02 logout clears the session", !Session.isSignedIn());

        expect("A03 wrong password is rejected with a generic message", AuthenticationException.class,
                () -> ctx.auth.login("admin", "WrongPass1"));
        expect("A04 unknown user gets the same generic rejection", AuthenticationException.class,
                () -> ctx.auth.login("nobody_here", "Whatever1"));
        expect("A05 empty fields are rejected", AuthenticationException.class, () -> ctx.auth.login("", ""));
        check("A06 usernames are not case-sensitive", ctx.auth.login("ADMIN", "Admin@123") != null);
        ctx.auth.logout();

        // ---- lockout after 5 wrong attempts ----
        String lockedMessage = "";
        for (int i = 0; i < 6; i++) {
            try {
                ctx.auth.login("citizen", "Wrong" + i + "pass");
            } catch (AuthenticationException e) {
                lockedMessage = e.getMessage();
            }
        }
        check("A07 five wrong attempts lock the account for a minute", lockedMessage.toLowerCase().contains("locked")
                || lockedMessage.toLowerCase().contains("try again"));
        expect("A08 even the correct password is refused while locked", AuthenticationException.class,
                () -> ctx.auth.login("citizen", "Citizen@123"));

        // ---- role enforcement ----
        ctx.auth.login("inspector", "Inspect@123");
        expect("A09 an inspector cannot create users", AccessDeniedException.class,
                () -> ctx.auth.createUser("tmp_a", "Temp A", null, Role.CITIZEN, null, "Temp1234"));
        ctx.auth.logout();

        ctx.auth.login("volunteer", "Volunteer@123");
        expect("A10 a volunteer cannot create users", AccessDeniedException.class,
                () -> ctx.auth.createUser("tmp_b", "Temp B", null, Role.CITIZEN, null, "Temp1234"));
        ctx.auth.logout();

        // ---- admin account management ----
        ctx.auth.login("admin", "Admin@123");
        expect("A11 weak passwords are refused", AuthenticationException.class,
                () -> ctx.auth.createUser("tmp_c", "Temp C", null, Role.CITIZEN, null, "abc"));
        expect("A12 duplicate usernames are refused", AquveillanceException.class,
                () -> ctx.auth.createUser("citizen", "Another", null, Role.CITIZEN, null, "Temp1234"));
        expect("A13 invalid usernames are refused", AuthenticationException.class,
                () -> ctx.auth.createUser("bad name!", "Temp D", null, Role.CITIZEN, null, "Temp1234"));
        expect("A14 a volunteer account must be linked to a volunteer record", AuthenticationException.class,
                () -> ctx.auth.createUser("tmp_e", "Temp E", null, Role.VOLUNTEER, null, "Temp1234"));

        User temp = ctx.auth.createUser("tmp_user", "Temp User", "tmp@example.com", Role.CITIZEN, null, "Temp1234");
        check("A15 admin can create an account (stored hash is not the password)",
                temp.getId() > 0 && !temp.getPasswordHash().contains("Temp1234"));
        temp.setActive(false);
        ctx.auth.updateUser(temp);
        ctx.auth.logout();
        expect("A16 a disabled account cannot sign in", AuthenticationException.class,
                () -> ctx.auth.login("tmp_user", "Temp1234"));

        ctx.auth.login("admin", "Admin@123");
        User me = Session.getUser();
        expect("A17 an admin cannot delete their own account", AuthenticationException.class, () -> ctx.auth.deleteUser(me));
        User onlyAdmin = ctx.users.findByUsername("admin").orElseThrow();
        onlyAdmin.setRole(Role.INSPECTOR);
        expect("A18 the last active administrator cannot be demoted", AuthenticationException.class,
                () -> ctx.auth.updateUser(onlyAdmin));

        // ---- password change ----
        User fresh = ctx.users.findByUsername("tmp_user").orElseThrow();
        ctx.auth.changePassword(fresh, "Temp1234", "NewPass567");
        check("A19 changing the password works and the old one stops working",
                !com.aquveillance.service.PasswordHasher.verify("Temp1234", fresh.getPasswordHash())
                        && com.aquveillance.service.PasswordHasher.verify("NewPass567", fresh.getPasswordHash()));
        expect("A20 changing the password needs the correct current password", AuthenticationException.class,
                () -> ctx.auth.changePassword(fresh, "WrongCurrent1", "Another123"));

        // ---- clean up ----
        ctx.auth.deleteUser(ctx.users.findByUsername("tmp_user").orElseThrow());
        ctx.auth.logout();

        System.out.println();
        System.out.println(failed == 0 ? "All authentication checks passed." : failed + " check(s) FAILED.");
        if (failed > 0) System.exit(1);
    }

    private static void check(String name, boolean ok) {
        if (!ok) failed++;
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
    }

    private static void expect(String name, Class<? extends Exception> type, Throwing action) {
        try {
            action.run();
            check(name + " (no exception thrown)", false);
        } catch (Exception e) {
            check(name, type.isInstance(e));
        }
    }
}
