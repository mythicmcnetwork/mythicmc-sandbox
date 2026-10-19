package com.mythicmc.sandboxmc.particle;

/**
 * How a composed {@link ParticleSpec} lives in the world: PLAYER (follows an entity: a trail or NPC aura) or AMBIENT
 * (pinned to a point in a house and re-emitted on a cycle; see {@link AmbientParticleStore}). Both are client-side particle packets only.
 */
public enum ParticleType {
    PLAYER,
    AMBIENT
}
