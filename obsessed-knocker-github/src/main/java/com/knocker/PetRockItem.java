package com.knocker;

import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class PetRockItem extends Item {
    public PetRockItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext ctx) {
        World w = ctx.getWorld();
        if (w.isClient) return ActionResult.SUCCESS;
        BlockPos p = ctx.getBlockPos().offset(ctx.getSide());
        PetRockEntity r = ModEntities.PET_ROCK.create(w);
        r.refreshPositionAndAngles(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, ctx.getPlayerYaw(), 0);
        r.setPersistent();
        w.spawnEntity(r);
        ctx.getStack().decrement(1);
        return ActionResult.CONSUME;
    }
}
