package dev.doseclick.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MouseHandler.class)
public interface MouseAccessor {
    @Accessor("xpos")
    void doseclick$setX(double x);

    @Accessor("ypos")
    void doseclick$setY(double y);

    @Accessor("xpos")
    double doseclick$getX();

    @Accessor("ypos")
    double doseclick$getY();
}
