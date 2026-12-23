package com.axena.raingrowth;

import org.bukkit.HeightMap;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.event.block.BlockGrowEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RainGrowthTest {

    private static final int CROP_Y = 64;
    private static final Set<Material> CROPS = Set.of(Material.WHEAT, Material.CARROTS);

    private ServerMock server;
    private Material crop = Material.WHEAT;
    private boolean raining = true;
    private double temperature = 0.8;
    private int highestBlock = CROP_Y;

    @BeforeEach
    void setUp() {
        // The test server has no crop ages of its own.
        server = MockBukkit.mock(new ServerMock() {
            @Override
            public BlockData createBlockData(Material material) {
                return CROPS.contains(material) ? cropData(material, 0) : super.createBlockData(material);
            }
        });
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void enable(String config) {
        enable(config, "wheat");
    }

    private void enable(String config, String crops) {
        MockBukkit.loadWithConfig(RainGrowth.class,
                new ByteArrayInputStream(("check-for-updates: false\ncrops: [" + crops + "]\n" + config).getBytes(StandardCharsets.UTF_8)));
    }

    private static Ageable cropData(Material material, int startAge) {
        AtomicInteger age = new AtomicInteger(startAge);
        Ageable data = mock(Ageable.class);
        when(data.getMaterial()).thenReturn(material);
        when(data.getMaximumAge()).thenReturn(7);
        when(data.getAge()).thenAnswer(call -> age.get());
        doAnswer(call -> {
            age.set(call.getArgument(0));
            return null;
        }).when(data).setAge(anyInt());
        when(data.clone()).thenAnswer(call -> cropData(material, age.get()));
        return data;
    }

    /** Grows a crop and returns the age it ends up with. */
    private int grow(int from, int to) {
        World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        when(world.hasStorm()).thenReturn(raining);
        when(world.getHighestBlockYAt(anyInt(), anyInt(), eq(HeightMap.MOTION_BLOCKING))).thenReturn(highestBlock);

        Ageable before = cropData(crop, from);
        Block block = mock(Block.class);
        when(block.getWorld()).thenReturn(world);
        when(block.getType()).thenReturn(crop);
        when(block.getBlockData()).thenReturn(before);
        when(block.getTemperature()).thenReturn(temperature);
        when(block.getY()).thenReturn(CROP_Y);

        BlockData[] grown = {cropData(crop, to)};
        BlockState state = mock(BlockState.class);
        when(state.getType()).thenReturn(crop);
        when(state.getBlockData()).thenAnswer(call -> grown[0].clone());
        doAnswer(call -> {
            grown[0] = call.getArgument(0);
            return null;
        }).when(state).setBlockData(any());

        server.getPluginManager().callEvent(new BlockGrowEvent(block, state));
        return ((Ageable) grown[0]).getAge();
    }

    @Test
    void growsExtraStagesInTheRain() {
        enable("growth-multiplier: 3.0");
        assertEquals(4, grow(1, 2));
    }

    @Test
    void stopsWhenFullyGrown() {
        enable("growth-multiplier: 5.0");
        assertEquals(7, grow(5, 6));
    }

    @Test
    void growsNormallyWithoutRain() {
        enable("growth-multiplier: 3.0");
        raining = false;
        assertEquals(2, grow(1, 2));
    }

    @Test
    void growsNormallyUnderARoof() {
        enable("growth-multiplier: 3.0");
        highestBlock = CROP_Y + 5;
        assertEquals(2, grow(1, 2));
    }

    @Test
    void growsNormallyWhereItSnowsOrNeverRains() {
        enable("growth-multiplier: 3.0");
        temperature = 0.0;
        assertEquals(2, grow(1, 2));
        temperature = 2.0;
        assertEquals(2, grow(1, 2));
    }

    @Test
    void leavesBoneMealAlone() {
        enable("growth-multiplier: 3.0");
        assertEquals(4, grow(1, 4));
    }

    @Test
    void onlyAffectsListedCrops() {
        enable("growth-multiplier: 3.0", "carrots");
        assertEquals(2, grow(1, 2));
        crop = Material.CARROTS;
        assertEquals(4, grow(1, 2));
    }

    @Test
    void leavesDisabledWorldsAlone() {
        enable("growth-multiplier: 3.0\ndisabled-worlds: [world]");
        assertEquals(2, grow(1, 2));
    }

    private void reload(String config) throws IOException {
        var folder = server.getPluginManager().getPlugin("RainGrowth").getDataFolder().toPath();
        Files.createDirectories(folder);
        Files.writeString(folder.resolve("config.yml"), "check-for-updates: false\n" + config);
        server.dispatchCommand(server.getConsoleSender(), "raingrowth reload");
    }

    @Test
    void reloadReplacesTheCropList() throws IOException {
        enable("growth-multiplier: 3.0", "wheat");
        reload("growth-multiplier: 4.0\ncrops: [carrots]");
        assertEquals(2, grow(1, 2));
        crop = Material.CARROTS;
        assertEquals(5, grow(1, 2));
    }
}
