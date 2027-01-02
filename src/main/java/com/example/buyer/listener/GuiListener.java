package com.example.buyer.listener;

import com.example.buyer.BuyerPlugin;
import com.example.buyer.autosell.AutoSellManager;
import com.example.buyer.config.BuyerConfig;
import com.example.buyer.config.CategoryConfig;
import com.example.buyer.config.ItemConfig;
import com.example.buyer.economy.EconomyHook;
import com.example.buyer.gui.BuyerHolder;
import com.example.buyer.gui.CategoryMenu;
import com.example.buyer.gui.ItemMenu;
import com.example.buyer.gui.SearchMenu;
import com.example.buyer.progression.ProgressionManager;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.*;

public class GuiListener implements Listener {
    private final BuyerPlugin plugin;

    public GuiListener(BuyerPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof BuyerHolder) event.setCancelled(true);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof BuyerHolder holder)) return;
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) return;

        if (player.getGameMode() == GameMode.CREATIVE) {
            player.sendMessage("§cВ творческом режиме продажа запрещена.");
            return;
        }

        int slot = event.getRawSlot();
        if (slot < 0 || slot >= event.getInventory().getSize()) return;

        switch (holder.getType()) {
            case CATEGORY -> handleCategoryClick(player, slot);
            case ITEM -> handleItemClick(player, holder, slot, event.getClick());
            case SEARCH -> handleSearchClick(player, holder, slot, event.getClick());
            case LEVEL_INFO -> handleLevelInfoClick(player, slot);
        }
    }

    private void handleCategoryClick(Player player, int slot) {
        BuyerConfig config = plugin.getBuyerConfig();
        if (slot == config.getCategorySize() - 1) {
            CategoryMenu.openLevelInfo(player, config, plugin.getProgressionManager());
            return;
        }
        for (CategoryConfig cat : config.getCategories().values()) {
            if (cat.getSlot() == slot) {
                ItemMenu.open(player, config, cat, 0, plugin.getProgressionManager(), plugin.getAutoSellManager());
                return;
            }
        }
    }

    private void handleItemClick(Player player, BuyerHolder holder, int slot, ClickType click) {
        BuyerConfig config = plugin.getBuyerConfig();
        ProgressionManager prog = plugin.getProgressionManager();
        CategoryConfig category = config.getCategories().get(holder.getCategoryId());
        if (category == null) return;

        if (slot == config.getBackSlot()) {
            CategoryMenu.open(player, config, prog);
            return;
        }
        if (slot == config.getPrevSlot()) {
            ItemMenu.open(player, config, category, holder.getPage() - 1, prog, plugin.getAutoSellManager());
            return;
        }
        if (slot == config.getNextSlot()) {
            ItemMenu.open(player, config, category, holder.getPage() + 1, prog, plugin.getAutoSellManager());
            return;
        }
        if (slot == config.getPageInfoSlot()) return;
        if (slot >= 45) return;

        List<ItemConfig> sorted = new ArrayList<>(category.getItems().values());
        sorted.sort(Comparator.comparingDouble(ItemConfig::getPrice));
        int index = holder.getPage() * 45 + slot;
        if (index < 0 || index >= sorted.size()) return;

        ItemConfig item = sorted.get(index);

        if (click.isRightClick() || click == ClickType.SHIFT_LEFT) {
            toggleAutoSell(player, item);
            ItemMenu.open(player, config, category, holder.getPage(), prog, plugin.getAutoSellManager());
            return;
        }

        sellItem(player, item);
    }

    private void handleSearchClick(Player player, BuyerHolder holder, int slot, ClickType click) {
        BuyerConfig config = plugin.getBuyerConfig();
        ProgressionManager prog = plugin.getProgressionManager();
        String query = holder.getSearchQuery();

        if (slot == 49) {
            CategoryMenu.open(player, config, prog);
            return;
        }
        if (slot == 45) {
            SearchMenu.open(player, config, query, holder.getPage() - 1, prog, plugin.getAutoSellManager());
            return;
        }
        if (slot == 48) {
            SearchMenu.open(player, config, query, holder.getPage() + 1, prog, plugin.getAutoSellManager());
            return;
        }
        if (slot == 53 || slot >= 45) return;

        Inventory inv = holder.getInventory();
        if (inv == null) return;
        ItemStack clicked = inv.getItem(slot);
        if (clicked == null) return;

        for (CategoryConfig cat : config.getCategories().values()) {
            for (ItemConfig item : cat.getItems().values()) {
                if (item.getMaterial() == clicked.getType()) {
                    if (click.isRightClick() || click == ClickType.SHIFT_LEFT) {
                        toggleAutoSell(player, item);
                        SearchMenu.open(player, config, query, holder.getPage(), prog, plugin.getAutoSellManager());
                    } else {
                        sellItem(player, item);
                    }
                    return;
                }
            }
        }
    }

    private void handleLevelInfoClick(Player player, int slot) {
        if (slot == 40) {
            CategoryMenu.open(player, plugin.getBuyerConfig(), plugin.getProgressionManager());
        }
    }

    private void toggleAutoSell(Player player, ItemConfig item) {
        AutoSellManager as = plugin.getAutoSellManager();
        if (as == null) return;
        boolean now = as.toggle(player, item.getMaterial());
        player.sendMessage("§7Автоскупка §f" + CategoryMenu.materialName(item.getMaterial())
                + " §7— " + (now ? "§aВкл" : "§cВыкл"));
    }

    private void sellItem(Player player, ItemConfig itemConfig) {
        Material material = itemConfig.getMaterial();
        Inventory inv = player.getInventory();

        int count = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = inv.getItem(i);
            if (stack != null && stack.getType() == material) count += stack.getAmount();
        }

        if (count == 0) {
            player.sendMessage("§cУ вас нет предмета для продажи.");
            return;
        }

        ProgressionManager prog = plugin.getProgressionManager();
        double multiplier = prog.getMultiplier(player.getUniqueId());
        double total = count * itemConfig.getPrice() * multiplier;

        EconomyHook eco = plugin.getEconomyHook();
        if (!eco.deposit(player, total)) {
            player.sendMessage("§cОшибка зачисления монет. Предметы не списаны.");
            return;
        }

        int remaining = count;
        for (int i = 0; i < 36 && remaining > 0; i++) {
            ItemStack stack = inv.getItem(i);
            if (stack != null && stack.getType() == material) {
                int take = Math.min(stack.getAmount(), remaining);
                stack.setAmount(stack.getAmount() - take);
                remaining -= take;
                if (stack.getAmount() <= 0) inv.setItem(i, null);
            }
        }

        player.sendMessage("§8✦ §aПродано §e" + count + " шт. §aза §e" + ItemMenu.fmt(total)
                + " §6монет §7(x" + ItemMenu.fmt(multiplier) + ")");

        Map<Material, Integer> sold = new HashMap<>();
        sold.put(material, count);
        prog.addProgress(player, sold);
    }
}
