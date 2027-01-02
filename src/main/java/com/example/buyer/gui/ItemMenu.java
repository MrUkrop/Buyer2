package com.example.buyer.gui;

import com.example.buyer.autosell.AutoSellManager;
import com.example.buyer.config.BuyerConfig;
import com.example.buyer.config.CategoryConfig;
import com.example.buyer.config.ItemConfig;
import com.example.buyer.progression.ProgressionManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class ItemMenu {
    private static final int PAGE_SIZE = 45;

    public static void open(Player player, BuyerConfig config, CategoryConfig category,
                            int page, ProgressionManager progression, AutoSellManager autoSell) {
        List<ItemConfig> all = new ArrayList<>(category.getItems().values());
        all.sort(Comparator.comparingDouble(ItemConfig::getPrice));

        int totalPages = Math.max(1, (int) Math.ceil(all.size() / (double) PAGE_SIZE));
        page = Math.max(0, Math.min(page, totalPages - 1));

        double multiplier = progression.getMultiplier(player.getUniqueId());

        String title = config.getItemTitle()
                .replace("%category%", category.getTitle())
                + " §8§l· §7" + (page + 1) + "§8/§7" + totalPages;
        BuyerHolder holder = new BuyerHolder(BuyerHolder.Type.ITEM, category.getId());
        holder.setPage(page);
        Inventory inv = Bukkit.createInventory(holder, config.getItemSize(), title);
        holder.setInventory(inv);

        int start = page * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, all.size());

        for (int i = start; i < end; i++) {
            ItemConfig item = all.get(i);
            int inInv = countItem(player, item.getMaterial());
            double finalPrice = item.getPrice() * multiplier;
            double totalSum = inInv * finalPrice;
            boolean auto = autoSell != null && autoSell.isAutoSell(player.getUniqueId(), item.getMaterial());

            ItemStack stack = new ItemStack(item.getMaterial());
            ItemMeta meta = stack.getItemMeta();
            meta.setDisplayName("§f✦ §x§F§F§D§7§0§0" + item.getDisplayName() + " §f✦");
            meta.setLore(Arrays.asList(
                    "§8━━━━━━━━━━━━━━━━━━",
                    "§7Цена за 1 шт.: §e" + fmt(finalPrice) + " §6монет",
                    "§7Базовая цена: §8" + fmt(item.getPrice()) + " §6монет",
                    "§7В инвентаре: §f" + inInv + " шт.",
                    "§7Сумма продажи: §a" + fmt(totalSum) + " §6монет",
                    "§7Автоскупка: " + (auto ? "§aВкл" : "§cВыкл"),
                    "",
                    "§aЛКМ — продать всё",
                    "§eПКМ — переключить автоскупку",
                    "§8━━━━━━━━━━━━━━━━━━"
            ));
            stack.setItemMeta(meta);
            inv.setItem(i - start, stack);
        }

        ItemStack frame = createButton(Material.GRAY_STAINED_GLASS_PANE, "§8");
        for (int i = 45; i < 54; i++) inv.setItem(i, frame);

        if (page > 0) inv.setItem(config.getPrevSlot(), createButton(Material.ARROW, "§e◀ Предыдущая"));
        if (page < totalPages - 1) inv.setItem(config.getNextSlot(), createButton(Material.ARROW, "§eСледующая ▶"));
        inv.setItem(config.getBackSlot(), createButton(Material.BARRIER, "§c✖ Назад к категориям"));
        inv.setItem(config.getPageInfoSlot(), createButton(Material.PAPER, "§7Страница " + (page + 1) + "/" + totalPages));

        player.openInventory(inv);
    }

    public static String fmt(double value) {
        return String.format(Locale.US, "%.1f", value);
    }

    private static int countItem(Player player, Material material) {
        int count = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack != null && stack.getType() == material) count += stack.getAmount();
        }
        return count;
    }

    public static ItemStack createButton(Material mat, String name) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(name);
        stack.setItemMeta(meta);
        return stack;
    }
}
