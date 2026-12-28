package mod.beethoven92.betterendforge.common.util;

import mod.beethoven92.betterendforge.BetterEnd;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenSpikes;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;

/** Saves the ground height of the obsidian pillars, so respawned pillars are placed at the same height again. */
public class EndPillarData extends WorldSavedData {
    private static final String NAME = BetterEnd.MOD_ID + "_pillars";

    private NBTTagCompound pillars = new NBTTagCompound();

    public EndPillarData(String name) {
        super(name);
    }

    public static int getGroundHeight(World world, WorldGenSpikes.EndSpike spike) {
        MapStorage storage = world.getPerWorldStorage();
        EndPillarData data = (EndPillarData) storage.getOrLoadData(EndPillarData.class, NAME);
        if (data == null) {
            data = new EndPillarData(NAME);
            storage.setData(NAME, data);
        }
        String pillarID = String.format("%d_%d", spike.getCenterX(), spike.getCenterZ());
        if (!data.pillars.hasKey(pillarID)) {
            data.pillars.setInteger(pillarID, findGroundHeight(world, spike));
            data.markDirty();
        }
        return data.pillars.getInteger(pillarID);
    }

    private static int findGroundHeight(World world, WorldGenSpikes.EndSpike spike) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(spike.getCenterX(), 0, spike.getCenterZ());
        int top = world.getHeight(pos.getX(), pos.getZ());
        for (int y = 1; y < top; y++) {
            if (world.getBlockState(pos.setPos(pos.getX(), y, pos.getZ())).getBlock() == Blocks.OBSIDIAN) {
                return y + getObsidianDepth(spike.getRadius());
            }
        }
        return top;
    }

    /** How deep the obsidian in the center of the pillar_base structures reaches into the ground. */
    private static int getObsidianDepth(int radius) {
        switch (radius) {
            case 3: return 1;
            case 5: return -1;
            default: return 0;
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        pillars = nbt.getCompoundTag("pillars");
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
        nbt.setTag("pillars", pillars);
        return nbt;
    }
}
