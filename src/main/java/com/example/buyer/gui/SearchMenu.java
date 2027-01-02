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

public class SearchMenu {
    private static final int PAGE_SIZE = 45;

    public static void open(Player player, BuyerConfig config, String query, int page,
                            ProgressionManager progression, AutoSellManager autoSell) {
        List<Match> matches = new ArrayList<>();
        String lower = query.toLowerCase();
        double multiplier = progression.getMultiplier(player.getUniqueId());

        for (CategoryConfig cat : config.getCategories().values()) {
            for (ItemConfig item : cat.getItems().values()) {
                String name = item.getDisplayName().toLowerCase();
                String mat = item.getMaterial().name().toLowerCase();
                if (name.contains(lower) || mat.contains(lower)) {
                    matches.add(new Match(item, cat.getId()));
                }
            }
        }

        matches.sort(Comparator.comparingDouble(m -> m.item.getPrice()));

        int totalPages = Math.max(1, (int) Math.ceil(matches.size() / (double) PAGE_SIZE));
        page = Math.max(0, Math.min(page, totalPages - 1));

        String title = "§8✦ §x§F§F§D§7§0§0Поиск: §f" + query + " §8✦ §7" + (page + 1) + "/" + totalPages;
        BuyerHolder holder = new BuyerHolder(BuyerHolder.Type.SEARCH, null, query);
        holder.setPage(page);
        Inventory inv = Bukkit.createInventory(holder, 54, title);
        holder.setInventory(inv);

        int start = page * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, matches.size());

        for (int i = start; i < end; i++) {
            Match match = matches.get(i);
            double finalPrice = match.item.getPrice() * multiplier;
            boolean auto = autoSell != null && autoSell.isAutoSell(player.getUniqueId(), match.item.getMaterial());

            ItemStack stack = new ItemStack(match.item.getMaterial());
            ItemMeta meta = stack.getItemMeta();
            meta.setDisplayName("§f✦ §x§F§F§D§7§0§0" + match.item.getDisplayName() + " §f✦");
            meta.setLore(Arrays.asList(
                    "§8━━━━━━━━━━━━━━━━━━",
                    "§7Цена: §e" + ItemMenu.fmt(finalPrice) + " §6монет",
                    "§7Категория: §f" + match.categoryId,
                    "§7Автоскупка: " + (auto ? "§aВкл" : "§cВыкл"),
                    "",
                    "§aЛКМ — продать всё",
                    "§eПКМ — переключить автоскупку",
                    "§8━━━━━━━━━━━━━━━━━━"
            ));
            stack.setItemMeta(meta);
            inv.setItem(i - start, stack);
        }

        ItemStack frame = ItemMenu.createButton(Material.GRAY_STAINED_GLASS_PANE, "§8");
        for (int i = 45; i < 54; i++) inv.setItem(i, frame);

        if (page > 0) inv.setItem(45, ItemMenu.createButton(Material.ARROW, "§e◀ Предыдущая"));
        if (page < totalPages - 1) inv.setItem(48, ItemMenu.createButton(Material.ARROW, "§eСледующая ▶"));
        inv.setItem(49, ItemMenu.createButton(Material.BARRIER, "§c✖ Назад"));
        inv.setItem(53, ItemMenu.createButton(Material.PAPER, "§7Страница " + (page + 1) + "/" + totalPages));

        player.openInventory(inv);
    }

    public record Match(ItemConfig item, String categoryId) {}
}
