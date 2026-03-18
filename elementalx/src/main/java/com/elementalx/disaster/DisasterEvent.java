package com.elementalx.disaster;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public class DisasterEvent {

    private final DisasterType type;
    private final ServerWorld world;
    private final BlockPos center;
    private final int intensity;   // 0=easy, 1=normal, 2=hell
    private final int radius;
    private int ticksRemaining;
    private final int totalTicks;

    public DisasterEvent(DisasterType type, ServerWorld world, BlockPos center,
                         int intensity, int radius, int durationTicks) {
        this.type = type;
        this.world = world;
        this.center = center;
        this.intensity = intensity;
        this.radius = radius;
        this.ticksRemaining = durationTicks;
        this.totalTicks = durationTicks;
    }

    public DisasterType getType()       { return type; }
    public ServerWorld getWorld()       { return world; }
    public BlockPos getCenter()         { return center; }
    public int getIntensity()           { return intensity; }
    public int getRadius()              { return radius; }
    public int getTicksRemaining()      { return ticksRemaining; }
    public int getTotalTicks()          { return totalTicks; }
    public boolean isFinished()         { return ticksRemaining <= 0; }

    public void tick() {
        ticksRemaining--;
    }
}
