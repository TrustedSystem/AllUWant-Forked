package person.mister.auw.mixin;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets beacons keep every effect, like in 1.7.10. The game only loads the ones of its own menu. */
@Mixin(BeaconBlockEntity.class)
abstract class BeaconBlockEntityMixin {
	@Inject(method = "loadEffect", at = @At("HEAD"), cancellable = true)
	private static void alluwant$loadAnyEffect(ValueInput input, String field, CallbackInfoReturnable<Holder<MobEffect>> info) {
		info.setReturnValue(input.read(field, BuiltInRegistries.MOB_EFFECT.holderByNameCodec()).orElse(null));
	}
}
