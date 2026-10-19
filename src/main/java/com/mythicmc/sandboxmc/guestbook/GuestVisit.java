package com.mythicmc.sandboxmc.guestbook;

/**
 * One visitor's record in a house's {@link Guestbook}: uuid (stored as a string for plain JSON), last-known username so it renders offline, first/last entry time and visit count. Mutable so a repeat visit updates it in place; no-arg constructor for Gson.
 */
public final class GuestVisit {

    private String uuid;
    private String name;
    private long firstVisit;
    private long lastVisit;
    private int visits;

    GuestVisit() {
    }

    GuestVisit(String uuid, String name, long now) {
        this.uuid = uuid;
        this.name = name;
        this.firstVisit = now;
        this.lastVisit = now;
        this.visits = 1;
    }

    public String uuid() {
        return uuid;
    }

    public String name() {
        return name;
    }

    public long firstVisit() {
        return firstVisit;
    }

    public long lastVisit() {
        return lastVisit;
    }

    public int visits() {
        return visits;
    }

    void touch(String name, long now) {
        this.name = name;
        this.lastVisit = now;
        this.visits++;
    }
}
