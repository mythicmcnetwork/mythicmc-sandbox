package com.mythicmc.sandboxmc.permission;

/**
 * How a player stands relative to the house they are inside, resolved by {@link Access} on every check from the current instance. {@link #ADMIN} is never resolved from location (admin mode short-circuits first) but is listed so capability policies can name it.
 */
public enum Relationship {

    /** Staff in {@code /admin} mode: treated as the owner of whatever house they stand in. */
    ADMIN,

    OWNER,

    /** A member the owner added to this house; their per-function grants are resolved in Access.can. */
    TRUSTED,

    VISITOR,

    /** The player is not inside any house or shared world. */
    NONE
}
