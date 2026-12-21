package net.exitvert.wacdo.models;

import java.util.Optional;

/**
 * The roles a collaborator can hold in the application.
 */
public enum Role {

    ADMIN,
    COLLAB,
    MANAGER;

    private static final String AUTHORITY_PREFIX = "ROLE_";

    /**
     * The authority granted to the collaborators holding this role, {@code ROLE_ADMIN} for
     * {@link #ADMIN}.
     *
     * @return the authority of the role
     */
    public String authority() {
        return AUTHORITY_PREFIX + name();
    }

    /**
     * The role carried by an authority, {@code ROLE_ADMIN} giving {@link #ADMIN}.
     *
     * @param authority the authority of a user, for instance {@code ROLE_ADMIN}
     * @return the role, or an empty optional when the authority names none
     */
    public static Optional<Role> fromAuthority(String authority) {
        String name = authority.startsWith(AUTHORITY_PREFIX)
                ? authority.substring(AUTHORITY_PREFIX.length())
                : authority;

        for (Role role : values()) {
            if (role.name().equals(name)) {
                return Optional.of(role);
            }
        }

        return Optional.empty();
    }
}
