package com.example.buyer;

import com.example.buyer.autosell.AutoSellManager;
import com.example.buyer.config.BuyerConfig;
import com.example.buyer.economy.EconomyHook;
import com.example.buyer.gui.CategoryMenu;
import com.example.buyer.gui.ItemMenu;
import com.example.buyer.gui.SearchMenu;
import com.example.buyer.listener.AutoSellListener;
import com.example.buyer.listener.GuiListener;
import com.example.buyer.progression.ProgressionManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;

public class BuyerPlugin extends JavaPlugin {
    private BuyerConfig buyerConfig;
    private EconomyHook economyHook;
    private ProgressionManager progressionManager;
    private AutoSellManager autoSellManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        economyHook = new EconomyHook();
        if (!economyHook.setup(this)) {
            getLogger().severe("Vault экономика не найдена! Плагин отключён.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        buyerConfig = new BuyerConfig(getConfig());
        progressionManager = new ProgressionManager(this, getConfig().getConfigurationSection("progression"));
        autoSellManager = new AutoSellManager(this);

        getServer().getPluginManager().registerEvents(new GuiListener(this), this);
        getServer().getPluginManager().registerEvents(new AutoSellListener(this), this);
        if (getCommand("buyer") != null) {
            getCommand("buyer").setTabCompleter(new BuyerTabCompleter(this));
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cТолько для игроков.");
            return true;
        }
        if (!player.hasPermission("buyer.use")) {
            player.sendMessage("§cНет прав.");
            return true;
        }

        if (args.length >= 1 && args[0].equalsIgnoreCase("reload")) {
            if (!player.hasPermission("buyer.admin")) {
                player.sendMessage("§cНет прав.");
                return true;
            }
            reloadConfig();
            buyerConfig = new BuyerConfig(getConfig());
            progressionManager = new ProgressionManager(this, getConfig().getConfigurationSection("progression"));
            player.sendMessage("§aКонфигурация перезагружена.");
            return true;
        }

        if (args.length >= 1 && args[0].equalsIgnoreCase("level")) {
            int level = progressionManager.getLevel(player.getUniqueId());
            double mult = progressionManager.getMultiplier(player.getUniqueId());
            player.sendMessage("§8✦ §x§F§F§D§7§0§0Скупщик §8✦");
            player.sendMessage("§7Уровень: §e" + level + "§8/§7" + progressionManager.getMaxLevel());
            player.sendMessage("§7Множитель цены: §ax" + ItemMenu.fmt(mult));
            var req = progressionManager.getRequirements(level);
            if (!req.isEmpty()) {
                player.sendMessage("§7Требования для следующего уровня:");
                req.forEach((mat, need) -> {
                    int has = progressionManager.getProgress(player.getUniqueId(), mat);
                    player.sendMessage("§8 • §f" + CategoryMenu.materialName(mat)
                            + " §7" + has + "§8/§7" + need);
                });
            } else {
                player.sendMessage("§aМаксимальный уровень достигнут!");
            }
            return true;
        }

        if (args.length >= 1 && args[0].equalsIgnoreCase("search")) {
            if (args.length < 2) {
                player.sendMessage("§cИспользование: §e/buyer search <название предмета>");
                return true;
            }
            String query = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
            if (query.isBlank()) {
                player.sendMessage("§cУкажите название предмета.");
                return true;
            }
            SearchMenu.open(player, buyerConfig, query, 0, progressionManager, autoSellManager);
            return true;
        }

        CategoryMenu.open(player, buyerConfig, progressionManager);
        return true;
    }

    public BuyerConfig getBuyerConfig() { return buyerConfig; }
    public EconomyHook getEconomyHook() { return economyHook; }
    public ProgressionManager getProgressionManager() { return progressionManager; }
    public AutoSellManager getAutoSellManager() { return autoSellManager; }
}
