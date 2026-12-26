package person.mister.auw.packets;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import person.mister.auw.BaseMod;
import person.mister.auw.EntityData;

/** The requests to the integrated server and its answers. */
public final class Packets {
	private static final Logger LOGGER = LoggerFactory.getLogger("alluwant");
	private static final int MAX_SIZE = 16 * 1024 * 1024;

	private Packets() {
	}

	private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String name) {
		return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("alluwant", name));
	}

	/** Puts a stack into a slot of the open container. */
	public record PacketModifySlot(int container, int slot, ItemStack stack) implements CustomPacketPayload {
		public static final Type<PacketModifySlot> TYPE = Packets.type("modify_slot");
		static final StreamCodec<RegistryFriendlyByteBuf, PacketModifySlot> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, PacketModifySlot::container,
			ByteBufCodecs.VAR_INT, PacketModifySlot::slot,
			ItemStack.OPTIONAL_STREAM_CODEC, PacketModifySlot::stack,
			PacketModifySlot::new
		);

		@Override
		public Type<PacketModifySlot> type() {
			return TYPE;
		}

		private void execute(ServerPlayer player) {
			AbstractContainerMenu menu = player.containerMenu;
			if (menu.containerId == container && slot >= 0 && slot < menu.slots.size()) {
				menu.getSlot(slot).set(stack.copy());
				menu.broadcastChanges();
			}
		}
	}

	/** Asks for the data of a tile entity. */
	public record PacketGetTileE(BlockPos pos) implements CustomPacketPayload {
		public static final Type<PacketGetTileE> TYPE = Packets.type("get_tile_entity");
		static final StreamCodec<RegistryFriendlyByteBuf, PacketGetTileE> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, PacketGetTileE::pos, PacketGetTileE::new
		);

		@Override
		public Type<PacketGetTileE> type() {
			return TYPE;
		}

		private void execute(ServerPlayer player) {
			ServerLevel level = player.level();
			BlockEntity tileEntity = level.isLoaded(pos) ? level.getBlockEntity(pos) : null;
			if (tileEntity != null) {
				ServerPlayNetworking.send(player, new PacketReturnTileE(pos, tileEntity.saveWithFullMetadata(level.registryAccess())));
			}
		}
	}

	public record PacketReturnTileE(BlockPos pos, CompoundTag tags) implements CustomPacketPayload {
		public static final Type<PacketReturnTileE> TYPE = Packets.type("return_tile_entity");
		static final StreamCodec<RegistryFriendlyByteBuf, PacketReturnTileE> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, PacketReturnTileE::pos, ByteBufCodecs.TRUSTED_COMPOUND_TAG, PacketReturnTileE::tags, PacketReturnTileE::new
		);

		@Override
		public Type<PacketReturnTileE> type() {
			return TYPE;
		}
	}

	/** Places a block with its tile entity. */
	public record PacketTileE(BlockPos pos, BlockState state, CompoundTag tags) implements CustomPacketPayload {
		public static final Type<PacketTileE> TYPE = Packets.type("tile_entity");
		static final StreamCodec<RegistryFriendlyByteBuf, PacketTileE> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, PacketTileE::pos,
			Block.BLOCK_STATE_REGISTRY_STREAM_CODEC, PacketTileE::state,
			ByteBufCodecs.TRUSTED_COMPOUND_TAG, PacketTileE::tags,
			PacketTileE::new
		);

		@Override
		public Type<PacketTileE> type() {
			return TYPE;
		}

		private void execute(ServerPlayer player) {
			ServerLevel level = player.level();
			if (!level.isInWorldBounds(pos) || !level.isLoaded(pos)) {
				return;
			}

			level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			BlockEntity tileEntity = level.getBlockEntity(pos);
			if (tileEntity != null) {
				tileEntity.loadWithComponents(TagValueInput.create(new ProblemReporter.ScopedCollector(LOGGER), level.registryAccess(), tags));
			} else if (state.hasBlockEntity()) {
				// A moving piston does not create its tile entity itself.
				tileEntity = BlockEntity.loadStatic(pos, state, tags, level.registryAccess());
				if (tileEntity == null) {
					return;
				}

				level.setBlockEntity(tileEntity);
			} else {
				return;
			}

			tileEntity.setChanged();
			level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
		}
	}

	/** Asks for the data of an entity. */
	public record PacketGetEntity(int id) implements CustomPacketPayload {
		public static final Type<PacketGetEntity> TYPE = Packets.type("get_entity");
		static final StreamCodec<RegistryFriendlyByteBuf, PacketGetEntity> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, PacketGetEntity::id, PacketGetEntity::new
		);

		@Override
		public Type<PacketGetEntity> type() {
			return TYPE;
		}

		private void execute(ServerPlayer player) {
			Entity entity = player.level().getEntity(id);
			if (entity == null || entity instanceof Player) {
				LOGGER.info("ENTITY NOT FOUND");
			} else {
				ServerPlayNetworking.send(player, new PacketReturnEntity(EntityData.save(entity), id));
			}
		}
	}

	public record PacketReturnEntity(CompoundTag tags, int id) implements CustomPacketPayload {
		public static final Type<PacketReturnEntity> TYPE = Packets.type("return_entity");
		static final StreamCodec<RegistryFriendlyByteBuf, PacketReturnEntity> CODEC = StreamCodec.composite(
			ByteBufCodecs.TRUSTED_COMPOUND_TAG, PacketReturnEntity::tags, ByteBufCodecs.VAR_INT, PacketReturnEntity::id, PacketReturnEntity::new
		);

		@Override
		public Type<PacketReturnEntity> type() {
			return TYPE;
		}
	}

	/**
	 * Spawns an entity with everything it rides on. In 1.7.10 a second packet killed the edited entity,
	 * here it is one so that the old entity stays when the new one can't be created.
	 */
	public record PacketEntity(CompoundTag tags, int idToKill) implements CustomPacketPayload {
		public static final int KILL_NOTHING = -1;
		public static final Type<PacketEntity> TYPE = Packets.type("entity");
		static final StreamCodec<RegistryFriendlyByteBuf, PacketEntity> CODEC = StreamCodec.composite(
			ByteBufCodecs.TRUSTED_COMPOUND_TAG, PacketEntity::tags, ByteBufCodecs.INT, PacketEntity::idToKill, PacketEntity::new
		);

		@Override
		public Type<PacketEntity> type() {
			return TYPE;
		}

		private void execute(ServerPlayer player) {
			ServerLevel level = player.level();
			List<Entity> chain = new ArrayList<>();
			for (CompoundTag current = tags; current != null; current = current.getCompound(EntityData.RIDING).orElse(null)) {
				Entity entity = EntityData.create(current, level);
				if (entity == null) {
					LOGGER.error("Can't create the entity {}", current.getStringOr(Entity.TAG_ID, ""));
					return;
				}

				chain.add(entity);
			}

			Entity old = idToKill == KILL_NOTHING ? null : level.getEntity(idToKill);
			while (old != null && !(old instanceof Player)) {
				Entity vehicle = old.getVehicle();
				old.discard();
				old = vehicle;
			}

			Entity rider = null;
			for (Entity entity : chain) {
				if (rider != null) {
					entity.snapTo(rider.getX(), rider.getY(), rider.getZ(), rider.getYRot(), rider.getXRot());
				}

				if (!level.addFreshEntity(entity)) {
					// Something else in the world has the same UUID, for example the entity a favorite was made of.
					entity.setUUID(java.util.UUID.randomUUID());
					level.addFreshEntity(entity);
				}

				if (rider != null) {
					rider.startRiding(entity, true, true);
				}

				rider = entity;
			}
		}
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().registerLarge(PacketModifySlot.TYPE, PacketModifySlot.CODEC, MAX_SIZE);
		PayloadTypeRegistry.serverboundPlay().register(PacketGetTileE.TYPE, PacketGetTileE.CODEC);
		PayloadTypeRegistry.serverboundPlay().registerLarge(PacketTileE.TYPE, PacketTileE.CODEC, MAX_SIZE);
		PayloadTypeRegistry.serverboundPlay().register(PacketGetEntity.TYPE, PacketGetEntity.CODEC);
		PayloadTypeRegistry.serverboundPlay().registerLarge(PacketEntity.TYPE, PacketEntity.CODEC, MAX_SIZE);
		PayloadTypeRegistry.clientboundPlay().registerLarge(PacketReturnTileE.TYPE, PacketReturnTileE.CODEC, MAX_SIZE);
		PayloadTypeRegistry.clientboundPlay().registerLarge(PacketReturnEntity.TYPE, PacketReturnEntity.CODEC, MAX_SIZE);
		ServerPlayNetworking.registerGlobalReceiver(PacketModifySlot.TYPE, (packet, context) -> packet.execute(context.player()));
		ServerPlayNetworking.registerGlobalReceiver(PacketGetTileE.TYPE, (packet, context) -> packet.execute(context.player()));
		ServerPlayNetworking.registerGlobalReceiver(PacketTileE.TYPE, (packet, context) -> packet.execute(context.player()));
		ServerPlayNetworking.registerGlobalReceiver(PacketGetEntity.TYPE, (packet, context) -> packet.execute(context.player()));
		ServerPlayNetworking.registerGlobalReceiver(PacketEntity.TYPE, (packet, context) -> packet.execute(context.player()));
		ClientPlayNetworking.registerGlobalReceiver(PacketReturnTileE.TYPE, (packet, context) -> BaseMod.receiveTileEntity(packet.pos, packet.tags));
		ClientPlayNetworking.registerGlobalReceiver(PacketReturnEntity.TYPE, (packet, context) -> BaseMod.receiveEntity(packet.tags, packet.id));
	}

	/** Does nothing on servers without the mod. */
	public static void send(CustomPacketPayload packet) {
		if (ClientPlayNetworking.canSend(packet.type())) {
			ClientPlayNetworking.send(packet);
		} else {
			Minecraft.getInstance().player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("All U Want is not installed on this server"));
		}
	}
}
