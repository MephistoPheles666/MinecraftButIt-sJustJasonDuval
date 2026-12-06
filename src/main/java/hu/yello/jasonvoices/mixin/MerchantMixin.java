package hu.yello.jasonvoices.mixin;

import hu.yello.jasonvoices.JasonVoices;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractVillager.class)
public abstract class MerchantMixin {
    @Inject(method="notifyTrade",at=@At("TAIL"))
    private void jasonvoices$trade(MerchantOffer offer,CallbackInfo ci) {
        AbstractVillager self=(AbstractVillager)(Object)this;
        if(self.level() instanceof ServerLevel && JasonVoices.director!=null) JasonVoices.director.trade(self);
    }
}
