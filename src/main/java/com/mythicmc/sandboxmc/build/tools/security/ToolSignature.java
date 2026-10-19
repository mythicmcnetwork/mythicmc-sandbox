package com.mythicmc.sandboxmc.build.tools.security;

import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.util.AtomicWrite;
import com.mythicmc.sandboxmc.util.SandboxPaths;
import net.minestom.server.item.ItemStack;
import net.minestom.server.tag.Tag;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Objects;

/**
 * HMAC over a tool item's type and settings, keyed by a server secret in data/tool-signature.key. A creative client
 * can set any item data, so a forged tool (say a 500-block brush) carries no valid signature and is not treated as a tool.
 */
public final class ToolSignature {
    public static final Tag<String> SIGNATURE = Tag.String("sandbox_build:sig");
    private static final int KEY_BYTES = 32;
    private static volatile byte[] key;

    private ToolSignature() {
    }

    public static ItemStack signed(ItemStack item) {
        return requiresSignature(item) ? item.withTag(SIGNATURE, sign(item)) : item;
    }

    public static Validity isValid(ItemStack item) {
        if (!requiresSignature(item)) {
            return Validity.VALID_NOT_NEEDED;
        }
        String signature = item.getTag(SIGNATURE);
        if (signature == null) {
            return Validity.INVALID_MISSING_SIG;
        }
        boolean matches = MessageDigest.isEqual(
                signature.getBytes(StandardCharsets.US_ASCII), sign(item).getBytes(StandardCharsets.US_ASCII));
        return matches ? Validity.VALID_CONFIRMED : Validity.INVALID_MISMATCH;
    }

    private static boolean requiresSignature(ItemStack item) {
        return item.hasTag(CreativeTool.TOOL_TYPE_TAG) || item.hasTag(CreativeTool.TOOL_DATA);
    }

    private static String sign(ItemStack item) {
        String payload = Objects.toString(item.getTag(CreativeTool.TOOL_TYPE_TAG), "") + '\u0000'
                + Objects.toString(item.getTag(CreativeTool.TOOL_DATA), "");
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key(), "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not sign build tool " + item.getTag(CreativeTool.TOOL_TYPE_TAG), e);
        }
    }

    private static byte[] key() {
        byte[] loaded = key;
        if (loaded != null) {
            return loaded;
        }
        synchronized (ToolSignature.class) {
            if (key == null) {
                key = loadOrCreateKey(SandboxPaths.data("tool-signature.key"));
            }
            return key;
        }
    }

    private static byte[] loadOrCreateKey(Path file) {
        try {
            if (Files.exists(file)) {
                byte[] stored = Base64.getDecoder().decode(Files.readString(file, StandardCharsets.US_ASCII).trim());
                if (stored.length < KEY_BYTES) {
                    throw new IllegalStateException("Tool signature key " + file + " is " + stored.length + " bytes, need " + KEY_BYTES);
                }
                return stored;
            }
            byte[] fresh = new byte[KEY_BYTES];
            new SecureRandom().nextBytes(fresh);
            Files.createDirectories(file.getParent());
            AtomicWrite.writeString(file, Base64.getEncoder().encodeToString(fresh));
            return fresh;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read or create the tool signature key " + file, e);
        }
    }

    public enum Validity {
        VALID_NOT_NEEDED(true),
        VALID_CONFIRMED(true),
        INVALID_MISSING_SIG(false),
        INVALID_MISMATCH(false),
        INVALID_ERROR(false);

        private final boolean valid;

        Validity(boolean valid) {
            this.valid = valid;
        }

        public boolean isValid() {
            return valid;
        }
    }
}
