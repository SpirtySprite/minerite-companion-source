package kiru.swing.modules.mining;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public final class MiningTerrain {
    public static boolean loaded(Minecraft mc,BlockPos pos){return mc.level.getChunkSource().getChunk(pos.getX()>>4,pos.getZ()>>4,net.minecraft.world.level.chunk.status.ChunkStatus.FULL,false)!=null;}
    private MiningTerrain(){}
}
