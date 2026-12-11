package com.aquveillance.service;

import com.aquveillance.dao.UserDao;
import com.aquveillance.exceptions.AuthenticationException;
import com.aquveillance.exceptions.DataAccessException;
import com.aquveillance.model.Permission;
import com.aquveillance.model.Role;
import com.aquveillance.model.User;
import com.aquveillance.exceptions.AccessDeniedException;
import com.aquveillance.util.TextUtil;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Sign-in, sign-up, password changes and user management, with brute-force lockout. */
public class AuthService {
    private static final int MAX_ATTEMPTS = 5;
    private static final long LOCK_MILLIS = 60_000;

    private static class FailState {
        int failures;
        long lockedUntil;
    }

    private final UserDao userDao;
    private final AuditService audit;
    private final Map<String, FailState> failures = new ConcurrentHashMap<>();

    public AuthService(UserDao userDao, AuditService audit) {
        this.userDao = userDao;
        this.audit = audit;
    }

    public boolean needsFirstSetup() throws DataAccessException {
        return userDao.count() == 0;
    }

    public User login(String username, String password) throws AuthenticationException, DataAccessException {
        String key = normalize(username);
        if (key.isEmpty() || password == null || password.isEmpty()) {
            throw new AuthenticationException("Enter your username and password.");
        }
        FailState state = failures.computeIfAbsent(key, k -> new FailState());
        synchronized (state) {
            long wait = state.lockedUntil - System.currentTimeMillis();
            if (wait > 0) {
                throw new AuthenticationException("Too many failed attempts. Try again in " + (wait / 1000 + 1) + " seconds.");
            }
            User user = userDao.findByUsername(key).orElse(null);
            boolean ok = user != null && PasswordHasher.verify(password, user.getPasswordHash());
            if (!ok) {
                state.failures++;
                if (state.failures >= MAX_ATTEMPTS) {
                    state.failures = 0;
                    state.lockedUntil = System.currentTimeMillis() + LOCK_MILLIS;
                    audit.log(null, "LOGIN_LOCKED", "Too many failed attempts for '" + key + "'");
                    throw new AuthenticationException("Too many failed attempts. The account is locked for one minute.");
                }
                throw new AuthenticationException("Invalid username or password.");
            }
            if (!user.isActive()) {
                throw new AuthenticationException("This account has been disabled. Contact an administrator.");
            }
            state.failures = 0;
            userDao.touchLogin(user.getId());
            Session.start(user);
            audit.log(user, "LOGIN", "Signed in as " + user.getRole());
            return user;
        }
    }

    public void logout() {
        User u = Session.getUser();
        if (u != null) audit.log(u, "LOGOUT", null);
        Session.end();
    }

    /** First launch: creates the initial administrator. Only allowed while no users exist. */
    public User createFirstAdmin(String username, String fullName, String email, String password)
            throws AuthenticationException, DataAccessException {
        if (!needsFirstSetup()) throw new AuthenticationException("Setup has already been completed.");
        return create(username, fullName, email, Role.ADMIN, null, password, null);
    }

    /** Public sign-up: always a Citizen account. */
    public User registerCitizen(String username, String fullName, String email, String password)
            throws AuthenticationException, DataAccessException {
        return create(username, fullName, email, Role.CITIZEN, null, password, null);
    }

    /** Administrator creates any kind of account. */
    public User createUser(String username, String fullName, String email, Role role, Integer volunteerId, String password)
            throws AuthenticationException, DataAccessException, AccessDeniedException {
        Session.require(Permission.MANAGE_USERS);
        return create(username, fullName, email, role, volunteerId, password, Session.getUser());
    }

    private User create(String username, String fullName, String email, Role role, Integer volunteerId,
                        String password, User actor) throws AuthenticationException, DataAccessException {
        String name = normalize(username);
        if (!name.matches("[a-z0-9._]{3,20}")) {
            throw new AuthenticationException("Username must be 3-20 characters: letters, digits, dot or underscore.");
        }
        if (TextUtil.isBlank(fullName)) throw new AuthenticationException("Full name is required.");
        if (!TextUtil.isBlank(email) && !email.trim().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new AuthenticationException("Enter a valid email address or leave it empty.");
        }
        String weak = PasswordHasher.checkStrength(password);
        if (weak != null) throw new AuthenticationException(weak);
        if (role == Role.VOLUNTEER && volunteerId == null) {
            throw new AuthenticationException("A Volunteer account must be linked to a volunteer record.");
        }
        User user = new User(name, TextUtil.toTitleCase(fullName), TextUtil.isBlank(email) ? null : email.trim(), role);
        user.setVolunteerId(role == Role.VOLUNTEER ? volunteerId : null);
        user.setPasswordHash(PasswordHasher.hash(password));
        userDao.add(user);
        audit.log(actor != null ? actor : user, actor == null ? "SIGN_UP" : "CREATE_USER",
                "Account '" + name + "' (" + role + ")");
        return user;
    }

    public void changePassword(User user, String current, String next) throws AuthenticationException, DataAccessException {
        if (!PasswordHasher.verify(current, user.getPasswordHash())) {
            throw new AuthenticationException("Your current password is incorrect.");
        }
        String weak = PasswordHasher.checkStrength(next);
        if (weak != null) throw new AuthenticationException(weak);
        String hash = PasswordHasher.hash(next);
        userDao.updatePassword(user.getId(), hash);
        user.setPasswordHash(hash);
        audit.log(user, "CHANGE_PASSWORD", null);
    }

    /** Administrator resets someone's password. */
    public void resetPassword(User target, String newPassword)
            throws AuthenticationException, DataAccessException, AccessDeniedException {
        Session.require(Permission.MANAGE_USERS);
        String weak = PasswordHasher.checkStrength(newPassword);
        if (weak != null) throw new AuthenticationException(weak);
        userDao.updatePassword(target.getId(), PasswordHasher.hash(newPassword));
        audit.log("RESET_PASSWORD", "Password reset for '" + target.getUsername() + "'");
    }

    /** Update role / status. The last active administrator can never be demoted or disabled. */
    public void updateUser(User target) throws AuthenticationException, DataAccessException, AccessDeniedException {
        Session.require(Permission.MANAGE_USERS);
        User existing = userDao.findById(target.getId()).orElseThrow(() -> new AuthenticationException("User not found."));
        boolean losingAdmin = existing.getRole() == Role.ADMIN && existing.isActive()
                && (target.getRole() != Role.ADMIN || !target.isActive());
        if (losingAdmin && userDao.countActiveAdmins() <= 1) {
            throw new AuthenticationException("There must always be at least one active administrator.");
        }
        if (target.getRole() == Role.VOLUNTEER && target.getVolunteerId() == null) {
            throw new AuthenticationException("A Volunteer account must be linked to a volunteer record.");
        }
        userDao.update(target);
        audit.log("UPDATE_USER", "'" + target.getUsername() + "' is now " + target.getRole()
                + (target.isActive() ? "" : " (disabled)"));
    }

    public void deleteUser(User target) throws AuthenticationException, DataAccessException, AccessDeniedException {
        Session.require(Permission.MANAGE_USERS);
        User me = Session.getUser();
        if (me != null && me.getId() == target.getId()) throw new AuthenticationException("You cannot delete your own account.");
        if (target.getRole() == Role.ADMIN && target.isActive() && userDao.countActiveAdmins() <= 1) {
            throw new AuthenticationException("There must always be at least one active administrator.");
        }
        userDao.delete(target.getId());
        audit.log("DELETE_USER", "Deleted account '" + target.getUsername() + "'");
    }

    private static String normalize(String username) {
        return username == null ? "" : username.trim().toLowerCase();
    }
}
