package com.example.buyer.progression;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class ProgressionManager {
    private final JavaPlugin plugin;
    private final File file;
    private YamlConfiguration data;

    private final int maxLevel;
    private final double maxMultiplier;
    private final String levelUpMessage;
    private final Map<Integer, Map<Material, Integer>> requirements = new LinkedHashMap<>();

    public ProgressionManager(JavaPlugin plugin, ConfigurationSection progressionSection) {
        this.plugin = plugin;
        if (progressionSection == null) {
            plugin.getLogger().severe("Секция 'progression' не найдена в config.yml!");
        }
        this.maxLevel = progressionSection != null ? Math.max(1, progressionSection.getInt("max-level", 10)) : 10;
        this.maxMultiplier = progressionSection != null ? progressionSection.getDouble("max-multiplier", 2.0) : 2.0;
        this.levelUpMessage = progressionSection != null
                ? progressionSection.getString("level-up-message", "§aСкупщик повышен до §e%level% §aуровня!")
                : "§aСкупщик повышен до §e%level% §aуровня!";

        ConfigurationSection reqSec = progressionSection != null
                ? progressionSection.getConfigurationSection("requirements")
                : null;

        if (reqSec == null) {
            plugin.getLogger().severe("Секция 'progression.requirements' не найдена в config.yml!");
        } else {
            for (String levelKey : reqSec.getKeys(false)) {
                try {
                    int level = Integer.parseInt(levelKey);
                    ConfigurationSection matSec = reqSec.getConfigurationSection(levelKey);
                    if (matSec == null) continue;
                    Map<Material, Integer> map = new LinkedHashMap<>();
                    for (String matKey : matSec.getKeys(false)) {
                        Material material = Material.matchMaterial(matKey);
                        if (material == null) {
                            plugin.getLogger().warning("Неизвестный материал в requirements: " + matKey);
                            continue;
                        }
                        map.put(material, matSec.getInt(matKey));
                    }
                    requirements.put(level, map);
                } catch (NumberFormatException e) {
                    plugin.getLogger().warning("Неверный ключ уровня: " + levelKey);
                }
            }
        }

        plugin.getLogger().info("Загружено уровней с требованиями: " + requirements.size());

        this.file = new File(plugin.getDataFolder(), "data.yml");
        if (!file.exists()) {
            try {
                plugin.getDataFolder().mkdirs();
                file.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Не удалось создать data.yml: " + e.getMessage());
            }
        }
        this.data = YamlConfiguration.loadConfiguration(file);
    }

    public int getLevel(UUID uuid) {
        return Math.max(1, Math.min(maxLevel, data.getInt("players." + uuid + ".level", 1)));
    }

    public double getMultiplier(UUID uuid) {
        int level = getLevel(uuid);
        if (level >= maxLevel) return maxMultiplier;
        double step = (maxMultiplier - 1.0) / (maxLevel - 1);
        return 1.0 + step * (level - 1);
    }

    public int getMaxLevel() { return maxLevel; }

    public Map<Material, Integer> getRequirements(int level) {
        return requirements.getOrDefault(level, Collections.emptyMap());
    }

    public int getProgress(UUID uuid, Material material) {
        return data.getInt("players." + uuid + ".progress." + material.name(), 0);
    }

    public boolean addProgress(Player player, Map<Material, Integer> sold) {
        UUID uuid = player.getUniqueId();
        int level = getLevel(uuid);
        if (level >= maxLevel) return false;

        Map<Material, Integer> req = getRequirements(level);
        if (req.isEmpty()) return false;

        for (Map.Entry<Material, Integer> entry : sold.entrySet()) {
            Material mat = entry.getKey();
            int add = entry.getValue();
            int cur = getProgress(uuid, mat);
            data.set("players." + uuid + ".progress." + mat.name(), cur + add);
        }

        boolean allDone = true;
        for (Map.Entry<Material, Integer> entry : req.entrySet()) {
            if (getProgress(uuid, entry.getKey()) < entry.getValue()) {
                allDone = false;
                break;
            }
        }

        if (allDone) {
            level++;
            data.set("players." + uuid + ".level", level);
            for (Material mat : req.keySet()) {
                data.set("players." + uuid + ".progress." + mat.name(), 0);
            }
            save();
            player.sendMessage(levelUpMessage
                    .replace("%level%", String.valueOf(level))
                    .replace("%multiplier%", String.format("%.2f", getMultiplier(uuid))));
            return true;
        }

        save();
        return false;
    }

    private void save() {
        try {
            data.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Не удалось сохранить data.yml: " + e.getMessage());
        }
    }
}
