package com.example.buyer;

import com.example.buyer.config.BuyerConfig;
import com.example.buyer.economy.EconomyHook;
import com.example.buyer.gui.CategoryMenu;
import com.example.buyer.gui.SearchMenu;
import com.example.buyer.listener.GuiListener;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;

public class BuyerPlugin extends JavaPlugin {
    private BuyerConfig buyerConfig;
    private EconomyHook economyHook;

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
        getServer().getPluginManager().registerEvents(new GuiListener(this), this);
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

        // /buyer reload
        if (args.length >= 1 && args[0].equalsIgnoreCase("reload")) {
            if (!player.hasPermission("buyer.admin")) {
                player.sendMessage("§cНет прав.");
                return true;
            }
            reloadConfig();
            buyerConfig = new BuyerConfig(getConfig());
            player.sendMessage("§aКонфигурация перезагружена.");
            return true;
        }

        // /buyer search <запрос>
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
            SearchMenu.open(player, buyerConfig, query, 0);
            return true;
        }

        // /buyer
        CategoryMenu.open(player, buyerConfig);
        return true;
    }

    public BuyerConfig getBuyerConfig() { return buyerConfig; }
    public EconomyHook getEconomyHook() { return economyHook; }
}
