package com.bbox.mixin;

import com.bbox.server.ThroughputTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Counts items leaving a marked hopper. {@code ejectItems} returns {@code true}
 * exactly once per single item pushed into the target container, so a RETURN
 * hook that fires when the return value is true counts one item per transfer —
 * exact regardless of terminal-vs-transit topology. Non-destructive: it only
 * observes; the vanilla transfer already happened.
 */
@Mixin(HopperBlockEntity.class)
public abstract class HopperBlockEntityMixin {

    @Inject(method = "ejectItems", at = @At("RETURN"))
    private static void bbox$countEject(Level level, BlockPos blockPos, HopperBlockEntity self,
                                        CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            ThroughputTracker.onEject(level, blockPos);
        }
    }
}
