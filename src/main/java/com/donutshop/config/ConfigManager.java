package com.donutshop.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ConfigManager {

    private final JavaPlugin plugin;

    private String economyProvider;
    private String coinsEngineCurrency;
    private String excellentEconomyCurrency;
    private String currencySymbol;
    private boolean useSmallCaps;

    private boolean prefixEnabled;
    // Swapped as a whole on reload: GUI clicks read it from other Folia region threads.
    private volatile Map<String, String> messages = new LinkedHashMap<>();

    private String mainMenuTitle;
    private int mainMenuSize;
    private boolean mainMenuFillerEnabled;
    private String mainMenuFillerMaterial;
    private String mainMenuFillerName;

    // Category GUI defaults
    private String defaultFillerMaterial;
    private String defaultFillerName;

    // Category GUI navigation defaults
    private NavigationConfig navBack;
    private NavigationConfig navPrev;
    private NavigationConfig navNext;
    private NavigationConfig navPageInfo;
    private NavigationConfig navClose;
    private List<String> itemLoreFormat;

    // Confirmation GUI button icons
    private ButtonConfig confirmDecrease1;
    private ButtonConfig confirmDecrease10;
    private ButtonConfig confirmDecrease64;
    private ButtonConfig confirmIncrease1;
    private ButtonConfig confirmIncrease10;
    private ButtonConfig confirmIncrease64;
    private ButtonConfig confirmCostInfo;
    private ButtonConfig confirmConfirmBtn;

    // Sound settings
    private String soundBuy;
    private String soundSell;
    private String soundError;
    private String soundOpenMenu;
    private String soundNavigate;

    // Transaction settings
    private int shiftClickAmount;
    private boolean middleClickSellAll;

    // Hourly shop settings
    private boolean hourlyShopEnabled;
    private int hourlyShopFeaturedSlot;
    private String hourlyShopGuiTitle;
    private int hourlyShopItemCount;
    private List<Integer> hourlyShopItemSlots;
    private String hourlyShopButtonMaterial;
    private String hourlyShopButtonName;
    private List<String> hourlyShopButtonLore;
    private boolean hourlyShopButtonGlow;
    private double hourlyRareThresholdPercent;
    private String hourlyRareAnnouncement;
    private String hourlyRareSound;
    private double hourlyRareSoundVolume;
    private double hourlyRareSoundPitch;

    // Swapped as a whole on reload: GUI clicks read it from other Folia region threads.
    private volatile Map<String, CategoryConfig> categories = new LinkedHashMap<>();

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
        plugin.saveDefaultConfig();
        reload();
    }

    public void reload() {
        plugin.reloadConfig();
        FileConfiguration config = plugin.getConfig();

        loadSettings(config);
        loadMessages(config);
        loadMainMenu(config);
        loadCategoryGUIDefaults(config);
        loadConfirmationGUI(config);
        loadCategories(config);
        loadHourlyShop(config);
    }

    // ── Settings ──────────────────────────────────────────────

    private void loadSettings(FileConfiguration config) {
        economyProvider = config.getString("settings.economy-provider", "auto");
        coinsEngineCurrency = config.getString("settings.coinsengine-currency", "coins");
        excellentEconomyCurrency = config.getString("settings.excellenteconomy-currency", "money");
        currencySymbol = config.getString("settings.currency-symbol", "$");
        useSmallCaps = config.getBoolean("settings.use-small-caps", true);

        // Sounds
        soundBuy = config.getString("settings.sounds.buy", "ENTITY_EXPERIENCE_ORB_PICKUP");
        soundSell = config.getString("settings.sounds.sell", "ENTITY_EXPERIENCE_ORB_PICKUP");
        soundError = config.getString("settings.sounds.error", "ENTITY_VILLAGER_NO");
        soundOpenMenu = config.getString("settings.sounds.open-menu", "UI_BUTTON_CLICK");
        soundNavigate = config.getString("settings.sounds.navigate", "UI_BUTTON_CLICK");

        // Transactions
        shiftClickAmount = Math.max(1, config.getInt("settings.transactions.shift-click-amount", 64));
        middleClickSellAll = config.getBoolean("settings.transactions.middle-click-sell-all", true);
    }

    // ── Messages ──────────────────────────────────────────────

    private void loadMessages(FileConfiguration config) {
        Map<String, String> loaded = new LinkedHashMap<>();
        prefixEnabled = config.getBoolean("messages.prefix-enabled", true);
        ConfigurationSection section = config.getConfigurationSection("messages");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                loaded.put(key, section.getString(key, ""));
            }
        }
        messages = loaded;
    }

    // ── Main Menu ─────────────────────────────────────────────

    private void loadMainMenu(FileConfiguration config) {
        mainMenuTitle = config.getString("main-menu.title", "Shop");
        mainMenuSize = config.getInt("main-menu.size", 27);
        mainMenuFillerEnabled = config.getBoolean("main-menu.filler.enabled", true);
        mainMenuFillerMaterial = config.getString("main-menu.filler.material", "BLACK_STAINED_GLASS_PANE");
        mainMenuFillerName = config.getString("main-menu.filler.name", " ");
    }

    // ── Category GUI Defaults ──────────────────────────────────

    private void loadCategoryGUIDefaults(FileConfiguration config) {
        defaultFillerMaterial = config.getString("category-gui.default-filler.material", "BLACK_STAINED_GLASS_PANE");
        defaultFillerName     = config.getString("category-gui.default-filler.name", " ");

        navBack = loadNavConfig(config, "category-gui.navigation.back", 18, "ARROW", "<gray>Back");
        navPrev = loadNavConfig(config, "category-gui.navigation.previous-page", 21, "ARROW", "<gray>Previous Page");
        navNext = loadNavConfig(config, "category-gui.navigation.next-page", 23, "ARROW", "<gray>Next Page");
        navPageInfo = loadNavConfig(config, "category-gui.navigation.page-info", 22, "PAPER", "<gray>Page {page}/{total}");
        navClose = loadNavConfig(config, "category-gui.navigation.close", 26, "BARRIER", "<red>Close");

        itemLoreFormat = config.getStringList("category-gui.item-lore");
        if (itemLoreFormat.isEmpty()) {
            itemLoreFormat = new ArrayList<>();
            itemLoreFormat.add("");
            itemLoreFormat.add("<gray>Cost: <green>{cost}");
        }
    }

    private NavigationConfig loadNavConfig(FileConfiguration config, String path, int defaultSlot,
                                           String defaultMaterial, String defaultName) {
        NavigationConfig nav = new NavigationConfig();
        nav.enabled = config.getBoolean(path + ".enabled", true);
        nav.slot = config.getInt(path + ".slot", defaultSlot);
        nav.material = config.getString(path + ".material", defaultMaterial);
        nav.name = config.getString(path + ".name", defaultName);
        nav.potionType = config.getString(path + ".potion-type", null);
        return nav;
    }

    // ── Confirmation GUI ──────────────────────────────────────

    private void loadConfirmationGUI(FileConfiguration config) {
        confirmDecrease1  = loadButtonConfig(config, "confirmation-gui.decrease-1",  "RED_STAINED_GLASS_PANE", "<red>-1");
        confirmDecrease10 = loadButtonConfig(config, "confirmation-gui.decrease-10", "RED_STAINED_GLASS_PANE", "<red>-10");
        confirmDecrease64 = loadButtonConfig(config, "confirmation-gui.decrease-64", "RED_STAINED_GLASS_PANE", "<red>-64");
        confirmIncrease1  = loadButtonConfig(config, "confirmation-gui.increase-1",  "LIME_STAINED_GLASS_PANE", "<green>+1");
        confirmIncrease10 = loadButtonConfig(config, "confirmation-gui.increase-10", "LIME_STAINED_GLASS_PANE", "<green>+10");
        confirmIncrease64 = loadButtonConfig(config, "confirmation-gui.increase-64", "LIME_STAINED_GLASS_PANE", "<green>+64");
        confirmCostInfo   = loadButtonConfig(config, "confirmation-gui.cost-info",   "PAPER", "<gray>ᴛᴏᴛᴀʟ ᴄᴏsᴛ");
        confirmConfirmBtn = loadButtonConfig(config, "confirmation-gui.confirm",      "LIME_STAINED_GLASS_PANE", "<green>ᴄᴏɴғɪʀᴍ ᴘᴜʀᴄʜᴀsᴇ");
    }

    private ButtonConfig loadButtonConfig(FileConfiguration config, String path,
                                          String defaultMaterial, String defaultName) {
        ButtonConfig btn = new ButtonConfig();
        btn.material = config.getString(path + ".material", defaultMaterial);
        btn.name = config.getString(path + ".name", defaultName);
        return btn;
    }

    // ── Hourly Shop ───────────────────────────────────────────

    private void loadHourlyShop(FileConfiguration config) {
        hourlyShopEnabled = config.getBoolean("hourly-shop.enabled", true);
        hourlyShopFeaturedSlot = config.getInt("hourly-shop.featured-slot", 4);
        hourlyShopGuiTitle = config.getString("hourly-shop.gui-title",
                "<gradient:#ff6b6b:#ffa07a>ʜᴏᴜʀʟʏ sʜᴏᴘ</gradient>");
        hourlyShopItemCount = config.getInt("hourly-shop.item-count", 3);

        List<?> rawSlots = config.getList("hourly-shop.item-slots");
        hourlyShopItemSlots = new ArrayList<>();
        if (rawSlots != null) {
            for (Object o : rawSlots) {
                if (o instanceof Number) hourlyShopItemSlots.add(((Number) o).intValue());
            }
        }

        // Auto-compute slots from item-count when item-slots is not configured or count doesn't match
        if (hourlyShopItemSlots.size() != hourlyShopItemCount) {
            hourlyShopItemSlots = computeDefaultItemSlots(hourlyShopItemCount);
        }

        hourlyShopButtonMaterial = config.getString("hourly-shop.button.material", "CLOCK");
        hourlyShopButtonName = config.getString("hourly-shop.button.name", "<yellow>⭐ ʜᴏᴜʀʟʏ sʜᴏᴘ");
        hourlyShopButtonLore = config.getStringList("hourly-shop.button.lore");
        hourlyShopButtonGlow = config.getBoolean("hourly-shop.button.glow", true);

        hourlyRareThresholdPercent = config.getDouble("hourly-shop.rare.threshold-percent", 5.0);
        hourlyRareAnnouncement = config.getString("hourly-shop.rare.announcement",
                "&d&l{names} &d&lis in the hourly shop!!");
        hourlyRareSound = config.getString("hourly-shop.rare.sound", "ENTITY_ENDER_DRAGON_GROWL");
        hourlyRareSoundVolume = config.getDouble("hourly-shop.rare.sound-volume", 1.0);
        hourlyRareSoundPitch = config.getDouble("hourly-shop.rare.sound-pitch", 1.0);
    }

    /**
     * Computes the default item slots for the hourly shop GUI based on the item count.
     * Slots are placed symmetrically in the centre row of a 27-slot inventory:
     *   1 → [13]
     *   2 → [11, 15]
     *   3 → [11, 13, 15]
     *   4 → [11, 12, 14, 15]
     *   5 → [11, 12, 13, 14, 15]
     * For counts > 5, items are spread across the full middle row (slots 9–17).
     */
    private List<Integer> computeDefaultItemSlots(int count) {
        switch (count) {
            case 1: return Arrays.asList(13);
            case 2: return Arrays.asList(11, 15);
            case 3: return Arrays.asList(11, 13, 15);
            case 4: return Arrays.asList(11, 12, 14, 15);
            case 5: return Arrays.asList(11, 12, 13, 14, 15);
            default: {
                // Spread across the middle row (slots 9–17 inclusive = 9 slots total)
                int available = 9;
                int clamped = Math.min(count, available);
                int startOffset = (available - clamped) / 2;
                List<Integer> slots = new ArrayList<>();
                for (int i = 0; i < clamped; i++) {
                    slots.add(9 + startOffset + i);
                }
                return slots;
            }
        }
    }

    // ── Categories ────────────────────────────────────────────

    private void loadCategories(FileConfiguration config) {
        Map<String, CategoryConfig> loaded = new LinkedHashMap<>();

        ConfigurationSection menuCats = config.getConfigurationSection("main-menu.categories");
        if (menuCats == null) {
            categories = loaded;
            return;
        }

        for (String id : menuCats.getKeys(false)) {
            ConfigurationSection iconSection = menuCats.getConfigurationSection(id);
            if (iconSection == null) continue;

            CategoryConfig cat = new CategoryConfig();
            cat.id = id;

            // Main-menu icon properties (using icon- prefixed keys)
            cat.slot = iconSection.getInt("slot", 0);
            cat.iconMaterial = iconSection.getString("icon-material", "STONE");
            cat.iconName = iconSection.getString("icon-name", id);
            cat.iconLore = iconSection.getStringList("icon-lore");
            cat.iconGlow = iconSection.getBoolean("icon-glow", false);
            cat.iconCustomModelData = iconSection.getInt("icon-custom-model-data", -1);

            // Category GUI properties (from categories.<id> section)
            ConfigurationSection catSection = config.getConfigurationSection("categories." + id);
            if (catSection != null) {
                cat.guiTitle = catSection.getString("title", id);
                cat.guiSize = catSection.getInt("size", 27);
                cat.fillerEnabled = catSection.getBoolean("filler.enabled", true);
                cat.fillerMaterial = catSection.getString("filler.material", defaultFillerMaterial);
                cat.fillerName = catSection.getString("filler.name", defaultFillerName);

                // Per-category currency override
                ConfigurationSection currSec = catSection.getConfigurationSection("currency");
                if (currSec != null) {
                    cat.currencyProvider = currSec.getString("provider", null);
                    cat.currencyId = currSec.getString("id", null);
                    cat.currencySymbol = currSec.getString("symbol", null);
                }

                // Per-category message overrides (e.g. "not enough pumpkins" instead of "money")
                ConfigurationSection msgSec = catSection.getConfigurationSection("messages");
                if (msgSec != null) {
                    for (String key : msgSec.getKeys(false)) {
                        cat.messages.put(key, msgSec.getString(key, ""));
                    }
                }

                cat.items = loadItems(catSection);
            } else {
                cat.guiTitle = id;
                cat.guiSize = 27;
                cat.fillerEnabled = true;
                cat.fillerMaterial = defaultFillerMaterial;
                cat.fillerName = defaultFillerName;
                cat.items = Collections.emptyList();
            }

            loaded.put(id, cat);
        }
        warnAboutArbitrage(loaded);
        categories = loaded;
    }

    /** Selling a material for more than it costs, or across currencies, is an unlimited money/currency source. */
    private void warnAboutArbitrage(Map<String, CategoryConfig> loaded) {
        Map<String, Map<String, double[]>> byMaterial = new LinkedHashMap<>();
        for (CategoryConfig cat : loaded.values()) {
            String currency = cat.hasCurrencyOverride() ? cat.currencyProvider + ":" + cat.currencyId : "default";
            for (ShopItem item : cat.items) {
                if (item.isCommandItem()) continue;
                double[] range = byMaterial.computeIfAbsent(item.material, k -> new LinkedHashMap<>())
                        .computeIfAbsent(currency, k -> new double[]{Double.MAX_VALUE, -1});
                if (item.buyPrice >= 0) range[0] = Math.min(range[0], item.buyPrice);
                if (item.sellPrice >= 0) range[1] = Math.max(range[1], item.sellPrice);
            }
        }
        for (Map.Entry<String, Map<String, double[]>> mat : byMaterial.entrySet()) {
            for (Map.Entry<String, double[]> sold : mat.getValue().entrySet()) {
                if (sold.getValue()[1] < 0) continue;
                for (Map.Entry<String, double[]> bought : mat.getValue().entrySet()) {
                    if (bought.getValue()[0] == Double.MAX_VALUE) continue;
                    if (!bought.getKey().equals(sold.getKey())) {
                        plugin.getLogger().warning("[Shop] " + mat.getKey() + " can be bought with '" + bought.getKey()
                                + "' and sold for '" + sold.getKey() + "': players can convert between these currencies.");
                    } else if (sold.getValue()[1] > bought.getValue()[0]) {
                        plugin.getLogger().severe("[Shop] " + mat.getKey() + " sells for " + sold.getValue()[1]
                                + " but can be bought for " + bought.getValue()[0] + " (" + sold.getKey()
                                + "): unlimited money exploit. Fix the prices.");
                    }
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    private List<ShopItem> loadItems(ConfigurationSection catSection) {
        List<?> rawList = catSection.getList("items");
        if (rawList == null) return Collections.emptyList();

        List<ShopItem> items = new ArrayList<>();
        for (Object obj : rawList) {
            if (!(obj instanceof Map)) continue;
            Map<String, Object> map = (Map<String, Object>) obj;

            ShopItem item = new ShopItem();
            item.material = String.valueOf(map.getOrDefault("material", "STONE"));
            item.name = map.containsKey("name") ? String.valueOf(map.get("name")) : null;
            if (map.containsKey("lore") && map.get("lore") instanceof List) {
                item.lore = ((List<?>) map.get("lore")).stream()
                        .map(String::valueOf).collect(java.util.stream.Collectors.toList());
            }
            item.buyPrice = map.containsKey("buy-price") ? ((Number) map.get("buy-price")).doubleValue() : -1;
            item.sellPrice = map.containsKey("sell-price") ? ((Number) map.get("sell-price")).doubleValue() : -1;
            if (!Double.isFinite(item.buyPrice) || !Double.isFinite(item.sellPrice)) {
                plugin.getLogger().severe("[Shop] Item " + item.material + " in '" + catSection.getName()
                        + "' has a non-finite price; buying and selling it are disabled.");
                item.buyPrice = -1;
                item.sellPrice = -1;
            }
            item.slot = map.containsKey("slot") ? ((Number) map.get("slot")).intValue() : -1;
            item.amount = map.containsKey("amount") ? ((Number) map.get("amount")).intValue() : 1;
            item.customModelData = map.containsKey("custom-model-data") ? ((Number) map.get("custom-model-data")).intValue() : -1;

            item.type = String.valueOf(map.getOrDefault("type", "ITEM")).toUpperCase();
            if (map.containsKey("commands") && map.get("commands") instanceof List) {
                item.commands = ((List<?>) map.get("commands")).stream()
                        .map(String::valueOf).collect(java.util.stream.Collectors.toList());
            } else if (map.containsKey("command")) {
                String cmd = String.valueOf(map.get("command"));
                item.commands = cmd.isEmpty() ? Collections.emptyList() : Collections.singletonList(cmd);
            }

            items.add(item);
        }
        return items;
    }

    // ── Accessors ─────────────────────────────────────────────

    public String getEconomyProvider() {
        return economyProvider;
    }

    public String getCoinsEngineCurrency() {
        return coinsEngineCurrency;
    }

    public String getExcellentEconomyCurrency() {
        return excellentEconomyCurrency;
    }

    public String getCurrencySymbol() {
        return currencySymbol;
    }

    public boolean useSmallCaps() {
        return useSmallCaps;
    }

    public String getMessage(String key) {
        String prefix = prefixEnabled ? messages.getOrDefault("prefix", "") : "";
        String msg = messages.getOrDefault(key, "");
        return msg.replace("{prefix}", prefix);
    }

    /** Like {@link #getMessage(String)}, but a category's own {@code messages} section wins. */
    public String getMessage(String key, CategoryConfig category) {
        if (category != null && category.messages.containsKey(key)) {
            String prefix = prefixEnabled ? messages.getOrDefault("prefix", "") : "";
            return category.messages.get(key).replace("{prefix}", prefix);
        }
        return getMessage(key);
    }

    public String getMainMenuTitle() {
        return mainMenuTitle;
    }

    public int getMainMenuSize() {
        return mainMenuSize;
    }

    public boolean isMainMenuFillerEnabled() {
        return mainMenuFillerEnabled;
    }

    public String getMainMenuFillerMaterial() {
        return mainMenuFillerMaterial;
    }

    public String getMainMenuFillerName() {
        return mainMenuFillerName;
    }

    public Map<String, CategoryConfig> getCategories() {
        return Collections.unmodifiableMap(categories);
    }

    public CategoryConfig getCategory(String id) {
        return categories.get(id);
    }

    public NavigationConfig getNavBack() { return navBack; }
    public NavigationConfig getNavPrev() { return navPrev; }
    public NavigationConfig getNavNext() { return navNext; }
    public NavigationConfig getNavPageInfo() { return navPageInfo; }
    public NavigationConfig getNavClose() { return navClose; }
    public List<String> getItemLoreFormat() { return itemLoreFormat; }
    public String getDefaultFillerMaterial() { return defaultFillerMaterial; }
    public String getDefaultFillerName() { return defaultFillerName; }

    // ── Confirmation GUI accessors ────────────────────────────

    public ButtonConfig getConfirmDecrease1()  { return confirmDecrease1; }
    public ButtonConfig getConfirmDecrease10() { return confirmDecrease10; }
    public ButtonConfig getConfirmDecrease64() { return confirmDecrease64; }
    public ButtonConfig getConfirmIncrease1()  { return confirmIncrease1; }
    public ButtonConfig getConfirmIncrease10() { return confirmIncrease10; }
    public ButtonConfig getConfirmIncrease64() { return confirmIncrease64; }
    public ButtonConfig getConfirmCostInfo()   { return confirmCostInfo; }
    public ButtonConfig getConfirmConfirmBtn() { return confirmConfirmBtn; }

    // ── Sound accessors ───────────────────────────────────────

    public String getSoundBuy() { return soundBuy; }
    public String getSoundSell() { return soundSell; }
    public String getSoundError() { return soundError; }
    public String getSoundOpenMenu() { return soundOpenMenu; }
    public String getSoundNavigate() { return soundNavigate; }

    // ── Transaction accessors ─────────────────────────────────

    public int getShiftClickAmount() { return shiftClickAmount; }
    public boolean isMiddleClickSellAll() { return middleClickSellAll; }

    // ── Hourly shop accessors ─────────────────────────────────

    public boolean isHourlyShopEnabled() { return hourlyShopEnabled; }
    public int getHourlyShopFeaturedSlot() { return hourlyShopFeaturedSlot; }
    public String getHourlyShopGuiTitle() { return hourlyShopGuiTitle; }
    public int getHourlyShopItemCount() { return hourlyShopItemCount; }
    public List<Integer> getHourlyShopItemSlots() { return hourlyShopItemSlots; }
    public String getHourlyShopButtonMaterial() { return hourlyShopButtonMaterial; }
    public String getHourlyShopButtonName() { return hourlyShopButtonName; }
    public List<String> getHourlyShopButtonLore() { return hourlyShopButtonLore; }
    public boolean isHourlyShopButtonGlow() { return hourlyShopButtonGlow; }
    public double getHourlyRareThresholdPercent() { return hourlyRareThresholdPercent; }
    public String getHourlyRareAnnouncement() { return hourlyRareAnnouncement; }
    public String getHourlyRareSound() { return hourlyRareSound; }
    public double getHourlyRareSoundVolume() { return hourlyRareSoundVolume; }
    public double getHourlyRareSoundPitch() { return hourlyRareSoundPitch; }

    // ── Inner data classes ────────────────────────────────────

    public static class NavigationConfig {
        private boolean enabled = true;
        private int slot;
        private String material;
        private String name;
        private String potionType;

        public boolean isEnabled() { return enabled; }
        public int getSlot() { return slot; }
        public String getMaterial() { return material; }
        public String getName() { return name; }
        public String getPotionType() { return potionType; }
    }

    public static class CategoryConfig {
        private String id;
        private int slot;
        private String iconMaterial;
        private String iconName;
        private List<String> iconLore;
        private boolean iconGlow;
        private int iconCustomModelData = -1;
        private String guiTitle;
        private int guiSize;
        private String fillerMaterial;
        private String fillerName;
        private boolean fillerEnabled;
        private List<ShopItem> items;
        private String currencyProvider;
        private String currencyId;
        private String currencySymbol;
        private final Map<String, String> messages = new LinkedHashMap<>();

        public String getId() { return id; }
        public int getSlot() { return slot; }
        public String getIconMaterial() { return iconMaterial; }
        public String getIconName() { return iconName; }
        public List<String> getIconLore() { return iconLore; }
        public boolean isIconGlow() { return iconGlow; }
        public int getIconCustomModelData() { return iconCustomModelData; }
        public String getGuiTitle() { return guiTitle; }
        public int getGuiSize() { return guiSize; }
        public String getFillerMaterial() { return fillerMaterial; }
        public String getFillerName() { return fillerName; }
        public boolean isFillerEnabled() { return fillerEnabled; }
        public List<ShopItem> getItems() { return items; }
        public String getCurrencyProvider() { return currencyProvider; }
        public String getCurrencyId() { return currencyId; }
        public String getCurrencySymbol() { return currencySymbol; }
        public boolean hasCurrencyOverride() { return currencyProvider != null && !currencyProvider.isEmpty(); }
    }

    public static class ShopItem {
        private String material;
        private String name;
        private List<String> lore;
        private double buyPrice = -1;
        private double sellPrice = -1;
        private int slot = -1;
        private int amount = 1;
        private int customModelData = -1;
        private String type = "ITEM";
        private List<String> commands = Collections.emptyList();

        public String getMaterial() { return material; }
        public String getName() { return name; }
        public List<String> getLore() { return lore; }
        public double getBuyPrice() { return buyPrice; }
        public double getSellPrice() { return sellPrice; }
        public int getSlot() { return slot; }
        public int getAmount() { return amount; }
        public int getCustomModelData() { return customModelData; }
        public String getType() { return type; }
        public List<String> getCommands() { return commands; }
        public boolean isCommandItem() { return "COMMAND".equalsIgnoreCase(type); }
    }

    public static class ButtonConfig {
        private String material;
        private String name;

        public String getMaterial() { return material; }
        public String getName() { return name; }
    }
}
