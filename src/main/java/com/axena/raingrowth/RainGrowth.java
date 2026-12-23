package com.axena.raingrowth;

import org.bstats.bukkit.Metrics;
import org.bukkit.Bukkit;
import org.bukkit.HeightMap;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Adds extra growth on top of each natural growth step, so nothing has to be scanned
 * and the server's random tick speed still applies.
 */
public class RainGrowth extends JavaPlugin implements Listener {

    private static final int BSTATS_ID = 36212;

    /** Below this it snows instead. Every vanilla biome without rain is above the maximum. */
    private static final double MIN_RAIN_TEMPERATURE = 0.15;
    private static final double MAX_RAIN_TEMPERATURE = 1.0;

    private final Set<Material> crops = EnumSet.noneOf(Material.class);
    private UpdateCheck updates;
    private double extraStages;
    private Set<String> disabledWorlds;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        new Metrics(this, BSTATS_ID);
        updates = new UpdateCheck(this, "Axenavi/RainGrowth", "raingrowth.update");
        Bukkit.getPluginManager().registerEvents(updates, this);
        loadSettings();
        getCommand("raingrowth").setExecutor(new ReloadCommand(this, this::loadSettings));
        Bukkit.getPluginManager().registerEvents(this, this);
    }

    private void loadSettings() {
        extraStages = Math.max(0, getConfig().getDouble("growth-multiplier", 1.5) - 1);
        disabledWorlds = new HashSet<>(getConfig().getStringList("disabled-worlds"));
        crops.clear();
        for (String name : getConfig().getStringList("crops")) {
            Material material = Material.matchMaterial(name);
            if (material != null && material.isBlock() && material.createBlockData() instanceof Ageable) {
                crops.add(material);
            } else {
                getLogger().warning("Not a crop that grows in stages: " + name);
            }
        }
        updates.setEnabled(getConfig().getBoolean("check-for-updates", true));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onGrow(BlockGrowEvent event) {
        Block block = event.getBlock();
        if (!crops.contains(block.getType()) || event.getNewState().getType() != block.getType()) return;
        if (!(block.getBlockData() instanceof Ageable before)) return;
        if (!(event.getNewState().getBlockData() instanceof Ageable after)) return;

        // Natural growth is one stage at a time. Bigger jumps are bone meal.
        if (after.getAge() - before.getAge() != 1 || !isRainedOn(block)) return;

        int age = Math.min(after.getMaximumAge(), after.getAge() + rollExtraStages());
        if (age == after.getAge()) return;
        after.setAge(age);
        event.getNewState().setBlockData(after);
    }

    private int rollExtraStages() {
        int whole = (int) extraStages;
        return whole + (ThreadLocalRandom.current().nextDouble() < extraStages - whole ? 1 : 0);
    }

    private boolean isRainedOn(Block block) {
        World world = block.getWorld();
        if (!world.hasStorm() || disabledWorlds.contains(world.getName())) return false;

        double temperature = block.getTemperature();
        if (temperature < MIN_RAIN_TEMPERATURE || temperature > MAX_RAIN_TEMPERATURE) return false;
        return world.getHighestBlockYAt(block.getX(), block.getZ(), HeightMap.MOTION_BLOCKING) <= block.getY();
    }
}
