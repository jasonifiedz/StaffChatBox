package com.example.staffchat;

import java.util.Locale;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;

/**
 * Decides whether an incoming chat {@link Component} is a StaffChat message.
 *
 * <p>The server's staff header is a gradient "Staff" built from {@code &#RRGGBB} codes. Bukkit's
 * {@code translateAlternateColorCodes('&', ...)} only converts single-letter codes (so {@code &l}
 * becomes bold) and leaves {@code &#hex} as literal text — so it arrives verbatim on the client
 * and makes a stable fingerprint. Signatures are read from {@link StaffChatConfig}.
 */
public final class StaffChatDetector {

    private StaffChatDetector() {
    }

    public static boolean isStaffChat(Component message) {
        if (message == null) {
            return false;
        }
        StaffChatConfig cfg = StaffChatConfig.get();

        String plain = message.getString().toUpperCase(Locale.ROOT);
        for (String sig : cfg.textSignatures) {
            if (sig == null || sig.isEmpty()) {
                continue;
            }
            String up = sig.toUpperCase(Locale.ROOT);
            if (plain.contains(up)) {
                return true;
            }
            // Tolerate a stripped leading '&' (e.g. "#22C2D8").
            if (up.startsWith("&") && plain.contains(up.substring(1))) {
                return true;
            }
        }

        return hasSignatureColor(message, cfg) || matchesExtraFilter(message.getString(), cfg);
    }

    /** True if the plain text contains any user-configured extra filter substring. */
    private static boolean matchesExtraFilter(String plain, StaffChatConfig cfg) {
        if (cfg.extraFilters.isEmpty()) {
            return false;
        }
        String haystack = cfg.filtersCaseSensitive ? plain : plain.toLowerCase(Locale.ROOT);
        for (String filter : cfg.extraFilters) {
            if (filter == null || filter.isEmpty()) {
                continue;
            }
            String needle = cfg.filtersCaseSensitive ? filter : filter.toLowerCase(Locale.ROOT);
            if (haystack.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasSignatureColor(Component component, StaffChatConfig cfg) {
        TextColor color = component.getStyle().getColor();
        if (color != null) {
            int rgb = color.getValue() & 0xFFFFFF;
            for (int sig : cfg.colorSignatures) {
                if (rgb == sig) {
                    return true;
                }
            }
        }
        for (Component sibling : component.getSiblings()) {
            if (hasSignatureColor(sibling, cfg)) {
                return true;
            }
        }
        return false;
    }
}
