package hu.yello.jasonvoices.client.mixin;

import hu.yello.jasonvoices.client.JasonVoicesClient;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundManager.class)
public abstract class SoundManagerMixin {
    @Inject(method="play",at=@At("HEAD"),cancellable=true)
    private void jasonvoices$replaceVoice(SoundInstance sound,CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
        if(JasonVoicesClient.shouldMute(sound)) cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
    }
}
