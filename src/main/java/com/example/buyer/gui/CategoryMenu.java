package com.example.buyer.gui;

import com.example.buyer.config.BuyerConfig;
import com.example.buyer.config.CategoryConfig;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CategoryMenu {
    public static void open(Player player, BuyerConfig config) {
        BuyerHolder holder = new BuyerHolder(BuyerHolder.Type.CATEGORY, null);
        Inventory inv = Bukkit.createInventory(holder, config.getCategorySize(), config.getCategoryTitle());
        holder.setInventory(inv);

        // Рамка из тёмного стекла
        ItemStack frame = createFrame();
        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, frame);
        }

        for (CategoryConfig cat : config.getCategories().values()) {
            ItemStack icon = new ItemStack(cat.getIcon());
            ItemMeta meta = icon.getItemMeta();
            meta.setDisplayName(cat.getDisplayName());
            meta.setLore(Arrays.asList(
                    "§8━━━━━━━━━━━━━━━━━━",
                    "§7Предметов в разделе: §f" + cat.getItems().size(),
                    "§7Нажмите, чтобы открыть",
                    "§8━━━━━━━━━━━━━━━━━━"
            ));
            icon.setItemMeta(meta);
            inv.setItem(cat.getSlot(), icon);
        }

        player.openInventory(inv);
    }

    private static ItemStack createFrame() {
        ItemStack glass = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = glass.getItemMeta();
        meta.setDisplayName("§8");
        glass.setItemMeta(meta);
        return glass;
    }
}
