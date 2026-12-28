package io.github.odieusg.gadgetsatchel.mixin;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ResultContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemCombinerMenu.class)
public interface ItemCombinerMenuAccessor {
    @Accessor("inputSlots")
    Container gadgetsatchel$inputSlots();

    @Accessor("resultSlots")
    ResultContainer gadgetsatchel$resultSlots();
}
