package com.mythicmc.sandboxmc.ux;

/**
 * Shared visual tokens for the player-list and sidebar surfaces.
 */
public final class VisualIdentity {
    public static final String PRIMARY = "#FF266E";
    public static final String TITLE = "#FF518E";
    public static final String INFRA = "#EA799F";
    public static final String CTA = "#FFE056";
    public static final String ONLINE = "#9DFF26";
    public static final String TARGET = "#D2FF63";
    public static final String SELECTION = "#A8FFE7";

    /** Legacy-code form consumed by Text.color and editable scoreboard JSON. */
    public static final String BRAND_TITLE = "#FF266E&lSANDBOX";
    /**
     * The sidebar's own title: the board names the server you stand on, so the word is the gamemode.
     */
    public static final String BOARD_TITLE = "#FF266E&lSANDBOX";
    public static final String BOARD_WORDMARK_MM = "<#FF266E><bold>SANDBOX</bold>";
    // The credit the license asks to keep visible.
    public static final String CREDIT = "ꜱᴀɴᴅʙᴏx ʙʏ ᴠɪᴄᴇɴᴛᴇ_1313";

    public static final String PROFILE_LABEL = "ᴘʀᴏғɪʟᴇ";
    public static final String SANDBOX_LABEL = "ꜱᴀɴᴅʙᴏx";
    public static final String WORLD_LABEL = "ᴡᴏʀʟᴅ";
    public static final String BUILD_MODE_LABEL = "ʙᴜɪʟᴅ ᴍᴏᴅᴇ";
    public static final String CREATIVE_SANDBOX_LABEL = "ᴄʀᴇᴀᴛɪᴠᴇ ꜱᴀɴᴅʙᴏx";

    private VisualIdentity() {
    }
}
