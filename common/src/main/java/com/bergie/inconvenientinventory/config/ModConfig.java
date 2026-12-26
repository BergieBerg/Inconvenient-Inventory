package com.bergie.inconvenientinventory.config;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class ModConfig {
    private static final Path CONFIG_PATH = Path.of("config", "inconvenient_inventory.toml");
    private static ModConfig instance;

    public enum DropMode {
        DROP_SINGLE_ONLY,
        DISABLED,
        VANILLA
    }

    public boolean disableShiftClick = true;
    public boolean disableDoubleClick = true;
    public boolean disableHotbarSwapping = true;
    public boolean disableMouseDragging = true;
    public boolean dropItemsWhenClosingInventory = true;
    public DropMode dropMode = DropMode.DROP_SINGLE_ONLY;

    public static ModConfig get() {
        if (instance == null) {
            load();
        }
        return instance;
    }

    public static void load() {
        instance = new ModConfig();

        try {
            Files.createDirectories(CONFIG_PATH.getParent());
        } catch (IOException e) {
            System.err.println("[Inconvenient Inventory] Failed to create config directory.");
        }

        try (CommentedFileConfig config = CommentedFileConfig.builder(CONFIG_PATH)
                .preserveInsertionOrder()
                .build()) {
            config.load();

            boolean needsSave = false;

            // Ensure every key exists, write default if missing, and apply comments
            if (!config.contains("disableShiftClick")) {
                config.set("disableShiftClick", true);
                needsSave = true;
            }
            config.setComment("disableShiftClick", "Disables shift-clicking (converts to a single pickup click)");
            instance.disableShiftClick = config.get("disableShiftClick");

            if (!config.contains("disableDoubleClick")) {
                config.set("disableDoubleClick", true);
                needsSave = true;
            }
            config.setComment("disableDoubleClick", "Disables double-clicking to gather items (converts to a single pickup click)");
            instance.disableDoubleClick = config.get("disableDoubleClick");

            if (!config.contains("disableHotbarSwapping")) {
                config.set("disableHotbarSwapping", true);
                needsSave = true;
            }
            config.setComment("disableHotbarSwapping", "Disables swapping items into hotbar using number keys (1-9) or offhand key (F)");
            instance.disableHotbarSwapping = config.get("disableHotbarSwapping");

            if (!config.contains("disableMouseDragging")) {
                config.set("disableMouseDragging", true);
                needsSave = true;
            }
            config.setComment("disableMouseDragging", "Disables dragging the mouse to spread/distribute items across slots");
            instance.disableMouseDragging = config.get("disableMouseDragging");

            if (!config.contains("dropItemsWhenClosingInventory")) {
                config.set("dropItemsWhenClosingInventory", true);
                needsSave = true;
            }
            config.setComment("dropItemsWhenClosingInventory", "Throw items that were in a crafting grid on the ground");
            instance.dropItemsWhenClosingInventory = config.get("dropItemsWhenClosingInventory");

            if (!config.contains("dropMode")) {
                config.set("dropMode", "DROP_SINGLE_ONLY");
                needsSave = true;
            }
            config.setComment("dropMode", """
                    Behavior of the drop key (Q) inside inventory:
                      'DROP_SINGLE_ONLY' - Press, Ctrl+Q, and holding drops only 1 item
                      'DISABLED' - Drop key is blocked inside inventory completely
                      'VANILLA' - Default vanilla behavior
                      (Clicking outside inventory always allows dropping items)""");

            String dropModeStr = config.get("dropMode");
            try {
                instance.dropMode = DropMode.valueOf(dropModeStr.toUpperCase());
            } catch (IllegalArgumentException e) {
                instance.dropMode = DropMode.DROP_SINGLE_ONLY;
                config.set("dropMode", "DROP_SINGLE_ONLY");
                needsSave = true;
            }

            if (needsSave || !Files.exists(CONFIG_PATH) || Files.size(CONFIG_PATH) == 0) {
                config.save();
            }
        } catch (Exception e) {
            System.err.println("[Inconvenient Inventory] Failed to load configuration, using defaults.");
            e.printStackTrace();
        }
    }
}