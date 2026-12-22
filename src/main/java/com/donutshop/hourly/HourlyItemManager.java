package com.donutshop.hourly;

import com.donutshop.DonutShop;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;

import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages the hourly rotating shop: loads the item pool from hourly-items.yml,
 * picks a weighted-random selection each hour (exactly at the top of the hour),
 * and broadcasts rare-item announcements to all online players.
 */
public class HourlyItemManager {

    private final DonutShop plugin;

    // Written on the global region thread, read on player region threads (Folia).
    private volatile List<HourlyItem> itemPool = new ArrayList<>();
    private volatile List<HourlyItem> currentItems = new ArrayList<>();
    private ScheduledTask scheduledTask;

    /** Tracks how many times each player has purchased each item in the current hour. */
    private final Map<UUID, Map<String, Integer>> playerPurchaseCounts = new ConcurrentHashMap<>();

    private static final long MILLIS_PER_HOUR = 3_600_000L;

    private volatile long lastRefreshHour = System.currentTimeMillis() / MILLIS_PER_HOUR;

    public HourlyItemManager(DonutShop plugin) {
        this.plugin = plugin;
    }

    /** Initial startup: load items, pick first set, schedule hourly refresh. */
    public void start() {
        loadItems();
        refresh();
        scheduleHourlyRefresh();
    }

    /** Reload after /shop reload: re-read files, re-pick, reschedule. */
    public void reload() {
        if (scheduledTask != null) {
            scheduledTask.cancel();
            scheduledTask = null;
        }
        loadItems();
        refresh();
        scheduleHourlyRefresh();
    }

    /** Cancel the scheduled task on shutdown. */
    public void shutdown() {
        if (scheduledTask != null) {
            scheduledTask.cancel();
            scheduledTask = null;
        }
    }

    // ── Item pool loading ─────────────────────────────────────

    private void loadItems() {
        File file = new File(plugin.getDataFolder(), "hourly-items.yml");
        if (!file.exists()) {
            plugin.saveResource("hourly-items.yml", false);
        }

        FileConfiguration config = YamlConfiguration.loadConfiguration(file);
        List<HourlyItem> newPool = new ArrayList<>();

        ConfigurationSection itemsSection = config.getConfigurationSection("items");
        if (itemsSection == null) {
            plugin.getLogger().warning("[HourlyShop] No 'items' section found in hourly-items.yml");
            itemPool = newPool;
            return;
        }

        for (String id : itemsSection.getKeys(false)) {
            ConfigurationSection sec = itemsSection.getConfigurationSection(id);
            if (sec == null) continue;

            String type = sec.getString("type", "material");
            String material = sec.getString("material", "STONE");
            String name = sec.getString("name", id);
            List<String> lore = sec.getStringList("lore");
            int weight = sec.getInt("weight", 100);
            String rawCost = sec.getString("cost", "-1");
            double cost = parseCost(rawCost);
            if (Double.isNaN(cost)) {
                plugin.getLogger().severe("[HourlyShop] Item '" + id + "' has an invalid cost '" + rawCost
                        + "' and was skipped. Use a number like 5000000 or 5m, or 'free'.");
                continue;
            }

            // Accept either a single "command" key or a "commands" list
            List<String> commands;
            if (sec.isList("commands")) {
                commands = sec.getStringList("commands");
            } else if (sec.contains("command")) {
                String cmd = sec.getString("command", "");
                commands = cmd.isEmpty() ? Collections.emptyList() : Collections.singletonList(cmd);
            } else {
                commands = Collections.emptyList();
            }

            newPool.add(new HourlyItem(id, type, material, name, lore, weight, cost, commands,
                    sec.getInt("purchaselimit", -1))
                    .withDisplay(sec.isSet("glint") ? sec.getBoolean("glint") : null,
                            sec.getInt("custom-model-data", 0)));
        }

        itemPool = newPool;
        plugin.getLogger().info("[HourlyShop] Loaded " + newPool.size() + " items into the hourly pool.");
    }

    // ── Item selection & announcements ────────────────────────

    /**
     * Pick a new set of items from the pool and, if any are rare, broadcast the announcement.
     * Also resets per-player purchase counts for the new hour.
     */
    public void refresh() {
        if (itemPool.isEmpty()) {
            currentItems = Collections.emptyList();
            return;
        }

        int count = Math.min(plugin.getConfigManager().getHourlyShopItemCount(), itemPool.size());
        currentItems = selectWeightedRandom(itemPool, count);

        // Reset purchase counts for the new rotation
        playerPurchaseCounts.clear();

        plugin.getLogger().info("[HourlyShop] Items refreshed: " +
                currentItems.stream().map(HourlyItem::getId).reduce((a, b) -> a + ", " + b).orElse("(none)"));

        announceRareItems();
    }

    private void announceRareItems() {
        int totalWeight = itemPool.stream().mapToInt(HourlyItem::getWeight).sum();
        if (totalWeight <= 0) return;

        double rareThreshold = plugin.getConfigManager().getHourlyRareThresholdPercent();
        List<HourlyItem> rareItems = new ArrayList<>();
        for (HourlyItem item : currentItems) {
            double pct = 100.0 * item.getWeight() / totalWeight;
            if (pct <= rareThreshold) {
                rareItems.add(item);
            }
        }

        if (rareItems.isEmpty()) return;

        // Build the comma-separated names string (strip color codes)
        StringJoiner names = new StringJoiner(", ");
        for (HourlyItem item : rareItems) {
            names.add(stripColors(item.getName()));
        }

        String announcementTemplate = plugin.getConfigManager().getHourlyRareAnnouncement();
        String announcement = announcementTemplate.replace("{names}", names.toString());

        // Support legacy &-codes in the announcement
        Component message = LegacyComponentSerializer.legacyAmpersand().deserialize(announcement);

        String soundName = plugin.getConfigManager().getHourlyRareSound();
        float volume = (float) plugin.getConfigManager().getHourlyRareSoundVolume();
        float pitch = (float) plugin.getConfigManager().getHourlyRareSoundPitch();

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage(message);
            if (soundName != null && !soundName.isEmpty() && !soundName.equalsIgnoreCase("NONE")) {
                try {
                    Sound sound = Sound.valueOf(soundName);
                    player.playSound(player.getLocation(), sound, volume, pitch);
                } catch (IllegalArgumentException ignored) {}
            }
        }
    }

    // ── Scheduling ────────────────────────────────────────────

    private void scheduleHourlyRefresh() {
        lastRefreshHour = System.currentTimeMillis() / MILLIS_PER_HOUR;

        // Follow the wall clock: tick-counted delays drift when the server lags
        scheduledTask = Bukkit.getGlobalRegionScheduler().runAtFixedRate(
                plugin,
                task -> {
                    long hour = System.currentTimeMillis() / MILLIS_PER_HOUR;
                    if (hour > lastRefreshHour) {
                        lastRefreshHour = hour;
                        refresh();
                    }
                },
                1L,
                1L
        );
    }

    // ── Weighted random selection without replacement ──────────

    private List<HourlyItem> selectWeightedRandom(List<HourlyItem> pool, int count) {
        List<HourlyItem> result = new ArrayList<>();
        List<HourlyItem> available = new ArrayList<>(pool);
        Random random = new Random();

        for (int i = 0; i < count && !available.isEmpty(); i++) {
            int totalWeight = available.stream().mapToInt(HourlyItem::getWeight).sum();
            int roll = random.nextInt(totalWeight);
            int cumulative = 0;
            for (Iterator<HourlyItem> it = available.iterator(); it.hasNext(); ) {
                HourlyItem item = it.next();
                cumulative += item.getWeight();
                if (roll < cumulative) {
                    result.add(item);
                    it.remove();
                    break;
                }
            }
        }
        return result;
    }

    // ── Utilities ─────────────────────────────────────────────

    /** Strip legacy &-codes and MiniMessage tags from a string for plain-text display. */
    private String stripColors(String text) {
        if (text == null) return "";
        return text.replaceAll("&[0-9a-fk-orA-FK-Or]", "")
                   .replaceAll("<[^>]+>", "");
    }

    /**
     * Parse a cost string such as "5000000", "5m", "50k", "2b", or "1t".
     * Returns -1 for free, NaN for anything invalid so a typo can never make an item free.
     */
    private static double parseCost(String cost) {
        if (cost == null || cost.isBlank()) return Double.NaN;
        cost = cost.trim().toLowerCase();
        if (cost.equals("-1") || cost.equals("free")) return -1;
        if (!cost.matches("^[0-9]+(\\.[0-9]+)?[kmbt]?$")) return Double.NaN;
        double multiplier = switch (cost.charAt(cost.length() - 1)) {
            case 't' -> 1_000_000_000_000d;
            case 'b' -> 1_000_000_000d;
            case 'm' -> 1_000_000d;
            case 'k' -> 1_000d;
            default -> 1d;
        };
        String number = multiplier == 1d ? cost : cost.substring(0, cost.length() - 1);
        double value = Double.parseDouble(number) * multiplier;
        return Double.isFinite(value) ? value : Double.NaN;
    }

    // ── Accessors ─────────────────────────────────────────────

    /** The items currently on offer in the hourly shop. */
    public List<HourlyItem> getCurrentItems() {
        return Collections.unmodifiableList(currentItems);
    }

    /** Identity check: a reload creates new instances, so stale references from before it are rejected. */
    public boolean isOnOffer(HourlyItem item) {
        return currentItems.contains(item);
    }

    /** The full weighted pool loaded from hourly-items.yml. */
    public List<HourlyItem> getItemPool() {
        return Collections.unmodifiableList(itemPool);
    }

    // ── Purchase-limit tracking ───────────────────────────────

    /** Returns how many times the given player has bought this item in the current hour. */
    public int getPurchaseCount(UUID playerUuid, String itemId) {
        Map<String, Integer> counts = playerPurchaseCounts.get(playerUuid);
        return counts != null ? counts.getOrDefault(itemId, 0) : 0;
    }

    /** Records one purchase of the given item for the player. */
    public void incrementPurchaseCount(UUID playerUuid, String itemId) {
        playerPurchaseCounts
                .computeIfAbsent(playerUuid, k -> new ConcurrentHashMap<>())
                .merge(itemId, 1, Integer::sum);
    }

    /** Records {@code amount} purchases of the given item for the player in a single operation. */
    public void addPurchaseCount(UUID playerUuid, String itemId, int amount) {
        if (amount <= 0) return;
        playerPurchaseCounts
                .computeIfAbsent(playerUuid, k -> new ConcurrentHashMap<>())
                .merge(itemId, amount, Integer::sum);
    }

    /** Returns true if the player has reached (or exceeded) this item's purchase limit. */
    public boolean isAtPurchaseLimit(UUID playerUuid, HourlyItem item) {
        int limit = item.getPurchaseLimit();
        if (limit < 0) return false;
        return getPurchaseCount(playerUuid, item.getId()) >= limit;
    }
}
