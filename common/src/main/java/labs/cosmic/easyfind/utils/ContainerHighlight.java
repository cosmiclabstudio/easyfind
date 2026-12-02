package labs.cosmic.easyfind.utils;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
//? if >=26.2 {
/*import net.minecraft.world.entity.EntityTypes;
*///?} else {
import net.minecraft.world.entity.EntityType;
//?}
import net.minecraft.world.entity.monster.Shulker;

import java.util.ArrayList;
import java.util.List;

/** Outlines a block through walls for a while, using an invisible glowing client-only shulker. */
public class ContainerHighlight {
    private static final int DURATION = 200;
    private static final List<Shulker> markers = new ArrayList<>();
    private static ClientLevel markerLevel;
    private static int nextId = -1_000_000;
    private static int ticksLeft;

    public static void show(BlockPos... positions) {
        clear();
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        markerLevel = level;
        ticksLeft = DURATION;
        for (BlockPos pos : positions) {
            if (pos == null) continue;
            Shulker marker = new Shulker(shulkerType(), level) {
                @Override
                public boolean isCurrentlyGlowing() {
                    return true;
                }

                @Override
                public boolean isInvisible() {
                    return true;
                }

                @Override
                public boolean isPickable() {
                    return false;
                }
            };
            marker.setId(nextId--);
            marker.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            marker.setNoGravity(true);
            marker.setNoAi(true);
            marker.setSilent(true);
            //? if >=1.21.1 {
            /*level.addEntity(marker);
            *///?} else {
            level.putNonPlayerEntity(marker.getId(), marker);
            //?}
            markers.add(marker);
        }
    }

    private static net.minecraft.world.entity.EntityType<Shulker> shulkerType() {
        //? if >=26.2 {
        /*return EntityTypes.SHULKER;
        *///?} else {
        return EntityType.SHULKER;
        //?}
    }

    static void tick() {
        if (markers.isEmpty()) return;
        if (--ticksLeft <= 0 || Minecraft.getInstance().level != markerLevel) clear();
    }

    private static void clear() {
        if (markerLevel != null && markerLevel == Minecraft.getInstance().level) {
            for (Shulker marker : markers) markerLevel.removeEntity(marker.getId(), Entity.RemovalReason.DISCARDED);
        }
        markers.clear();
        markerLevel = null;
    }
}
