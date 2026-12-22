package com.donutshop.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Parsed MiniMessage for menu titles, names and lore, which are rebuilt on every menu click.
 * Components are immutable, so one instance can be shared by all region threads.
 * Not meant for chat messages that carry player names.
 */
public final class Text {

    private static final int LIMIT = 4096;
    private static final Map<String, Component> CACHE = new ConcurrentHashMap<>();

    private Text() {}

    public static Component menu(String miniMessage) {
        Component parsed = CACHE.get(miniMessage);
        if (parsed == null) {
            parsed = MiniMessage.miniMessage().deserialize(miniMessage);
            if (CACHE.size() < LIMIT) CACHE.put(miniMessage, parsed);
        }
        return parsed;
    }

    /** Dropped on /shop reload so edited strings do not pile up. */
    public static void clear() {
        CACHE.clear();
    }
}
