package com.mythicmc.sandboxmc.menu;

public final class Style {
    public static final String SERVER = "#ed4ff5";
    public static final String CTA = "&e";
    public static final String DIVIDER = "#c43fd1";
    public static final String STAR = "#fcca56";
    public static final String NAV = "#54b4f0";
    public static final String DESTRUCTIVE = "#F55C5C";
    public static final String TITLE = "&8";
    public static final String LORE = "&7";
    public static final String SOON = "#9aa0a6";
    private static final String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";
    private static final String SMALL = "ᴀʙᴄᴅᴇғɢʜɪᴊᴋʟᴍɴᴏᴘǫʀsᴛᴜᴠᴡxʏᴢ";
    private Style() {}
    public static String smallCaps(String input) {
        if (input == null) return "";
        StringBuilder out = new StringBuilder(input.length());
        for (char c : input.toCharArray()) {
            int u = UPPER.indexOf(c); int l = LOWER.indexOf(c);
            if (u >= 0) out.append(SMALL.charAt(u));
            else if (l >= 0) out.append(SMALL.charAt(l));
            else out.append(c);
        }
        return out.toString();
    }
}
