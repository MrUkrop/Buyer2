package com.example.buyer.gui;

import com.example.buyer.config.BuyerConfig;
import com.example.buyer.config.CategoryConfig;
import com.example.buyer.progression.ProgressionManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class CategoryMenu {
    public static void open(Player player, BuyerConfig config, ProgressionManager progression) {
        BuyerHolder holder = new BuyerHolder(BuyerHolder.Type.CATEGORY, null);
        Inventory inv = Bukkit.createInventory(holder, config.getCategorySize(), config.getCategoryTitle());
        holder.setInventory(inv);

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

        int level = progression.getLevel(player.getUniqueId());
        double mult = progression.getMultiplier(player.getUniqueId());

        ItemStack info = new ItemStack(Material.EXPERIENCE_BOTTLE);
        ItemMeta infoMeta = info.getItemMeta();
        infoMeta.setDisplayName("§x§F§F§D§7§0§0✦ §eУровень скупщика §x§F§F§D§7§0§0✦");
        infoMeta.setLore(Arrays.asList(
                "§8━━━━━━━━━━━━━━━━━━",
                "§7Уровень: §e" + level + "§8/§7" + progression.getMaxLevel(),
                "§7Множитель цены: §ax" + String.format("%.2f", mult),
                "§aНажмите, чтобы посмотреть требования",
                "§8━━━━━━━━━━━━━━━━━━"
        ));
        info.setItemMeta(infoMeta);
        inv.setItem(config.getCategorySize() - 1, info);

        player.openInventory(inv);
    }

    public static void openLevelInfo(Player player, BuyerConfig config, ProgressionManager progression) {
        BuyerHolder holder = new BuyerHolder(BuyerHolder.Type.LEVEL_INFO, null);
        Inventory inv = Bukkit.createInventory(holder, 45, "§8✦ §eПрокачка скупщика §8✦");
        holder.setInventory(inv);

        int level = progression.getLevel(player.getUniqueId());
        double mult = progression.getMultiplier(player.getUniqueId());

        ItemStack info = new ItemStack(Material.EXPERIENCE_BOTTLE);
        ItemMeta infoMeta = info.getItemMeta();
        infoMeta.setDisplayName("§eУровень §f" + level + "§8/§7" + progression.getMaxLevel());
        infoMeta.setLore(Arrays.asList(
                "§8━━━━━━━━━━━━━━━━━━",
                "§7Множитель цены: §ax" + String.format("%.2f", mult),
                "§7Сдавайте нужные предметы, чтобы повысить уровень.",
                "§8━━━━━━━━━━━━━━━━━━"
        ));
        info.setItemMeta(infoMeta);
        inv.setItem(4, info);

        Map<Material, Integer> req = progression.getRequirements(level);
        int slot = 10;
        for (Map.Entry<Material, Integer> entry : req.entrySet()) {
            Material mat = entry.getKey();
            int need = entry.getValue();
            int have = progression.getProgress(player.getUniqueId(), mat);

            ItemStack stack = new ItemStack(mat);
            ItemMeta meta = stack.getItemMeta();
            meta.setDisplayName("§f✦ " + mat.name());
            meta.setLore(Arrays.asList(
                    "§8━━━━━━━━━━━━━━━━━━",
                    "§7Нужно сдать: §e" + need + " §7шт.",
                    "§7Уже сдано: §a" + have + " §7шт.",
                    "§7Осталось: §c" + Math.max(0, need - have) + " §7шт.",
                    "§8━━━━━━━━━━━━━━━━━━"
            ));
            stack.setItemMeta(meta);
            inv.setItem(slot++, stack);
        }

        if (req.isEmpty()) {
            ItemStack max = new ItemStack(Material.NETHER_STAR);
            ItemMeta meta = max.getItemMeta();
            meta.setDisplayName("§x§F§F§D§7§0§0✦ Максимальный уровень ✦");
            meta.setLore(List.of("§7Вы уже достигли максимального уровня!"));
            max.setItemMeta(meta);
            inv.setItem(22, max);
        }

        ItemStack back = new ItemStack(Material.BARRIER);
        ItemMeta backMeta = back.getItemMeta();
        backMeta.setDisplayName("§c✖ Назад");
        back.setItemMeta(backMeta);
        inv.setItem(40, back);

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
