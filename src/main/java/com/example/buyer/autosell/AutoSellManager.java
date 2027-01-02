package com.example.buyer.autosell;

import com.example.buyer.BuyerPlugin;
import com.example.buyer.config.BuyerConfig;
import com.example.buyer.config.CategoryConfig;
import com.example.buyer.config.ItemConfig;
import com.example.buyer.economy.EconomyHook;
import com.example.buyer.gui.ItemMenu;
import com.example.buyer.progression.ProgressionManager;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class AutoSellManager {
    private final BuyerPlugin plugin;
    private final File file;
    private YamlConfiguration data;

    public AutoSellManager(BuyerPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "autosell.yml");
        if (!file.exists()) {
            try {
                plugin.getDataFolder().mkdirs();
                file.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Не удалось создать autosell.yml: " + e.getMessage());
            }
        }
        this.data = YamlConfiguration.loadConfiguration(file);
    }

    public boolean isAutoSell(UUID uuid, Material mat) {
        return data.getBoolean("players." + uuid + "." + mat.name() + ".enabled", false);
    }

    public int getBaseline(UUID uuid, Material mat) {
        return data.getInt("players." + uuid + "." + mat.name() + ".baseline", 0);
    }

    public boolean toggle(Player player, Material mat) {
        UUID uuid = player.getUniqueId();
        boolean now = !isAutoSell(uuid, mat);
        data.set("players." + uuid + "." + mat.name() + ".enabled", now);
        if (now) {
            data.set("players." + uuid + "." + mat.name() + ".baseline", countInInventory(player, mat));
        } else {
            data.set("players." + uuid + "." + mat.name() + ".baseline", 0);
        }
        save();
        return now;
    }

    public void process(Player player) {
        BuyerConfig config = plugin.getBuyerConfig();
        ProgressionManager prog = plugin.getProgressionManager();
        EconomyHook eco = plugin.getEconomyHook();
        UUID uuid = player.getUniqueId();

        Map<Material, ItemConfig> priceMap = new HashMap<>();
        for (CategoryConfig cat : config.getCategories().values()) {
            for (ItemConfig item : cat.getItems().values()) {
                priceMap.putIfAbsent(item.getMaterial(), item);
            }
        }

        double multiplier = prog.getMultiplier(uuid);
        Map<Material, Integer> sold = new HashMap<>();
        double total = 0;
        int totalItems = 0;

        for (Map.Entry<Material, ItemConfig> entry : priceMap.entrySet()) {
            Material mat = entry.getKey();
            if (!isAutoSell(uuid, mat)) continue;

            int current = countInInventory(player, mat);
            int baseline = getBaseline(uuid, mat);
            int excess = current - baseline;
            if (excess <= 0) continue;

            int removed = removeFromInventory(player.getInventory(), mat, excess);
            if (removed <= 0) continue;

            double sum = removed * entry.getValue().getPrice() * multiplier;
            if (!eco.deposit(player, sum)) {
                giveOrDrop(player, mat, removed);
                continue;
            }

            total += sum;
            totalItems += removed;
            sold.merge(mat, removed, Integer::sum);

            data.set("players." + uuid + "." + mat.name() + ".baseline", countInInventory(player, mat));
        }

        if (totalItems > 0) {
            save();
            player.sendMessage("§8✦ §aАвтоскупка: §e" + totalItems + " §aшт. → §e"
                    + ItemMenu.fmt(total) + " §6монет §7(x" + ItemMenu.fmt(multiplier) + ")");
            sold.forEach((mat, count) -> prog.addProgress(player, Map.of(mat, count)));
        }
    }

    private int countInInventory(Player player, Material mat) {
        int count = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack != null && stack.getType() == mat) count += stack.getAmount();
        }
        return count;
    }

    private int removeFromInventory(Inventory inv, Material mat, int amount) {
        int remaining = amount;
        int removed = 0;
        for (int i = 0; i < 36 && remaining > 0; i++) {
            ItemStack stack = inv.getItem(i);
            if (stack != null && stack.getType() == mat) {
                int take = Math.min(stack.getAmount(), remaining);
                stack.setAmount(stack.getAmount() - take);
                remaining -= take;
                removed += take;
                if (stack.getAmount() <= 0) inv.setItem(i, null);
            }
        }
        return removed;
    }

    private void giveOrDrop(Player player, Material mat, int amount) {
        int remaining = amount;
        while (remaining > 0) {
            int give = Math.min(64, remaining);
            player.getInventory().addItem(new ItemStack(mat, give));
            remaining -= give;
        }
    }

    private void save() {
        try {
            data.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Не удалось сохранить autosell.yml: " + e.getMessage());
        }
    }
}
