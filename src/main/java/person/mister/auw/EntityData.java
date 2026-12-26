package person.mister.auw;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

/** Entity data in the form of 1.7.10: the tags belong to the rider and hold its vehicle as "Riding". */
public final class EntityData {
	public static final String RIDING = "Riding";

	private EntityData() {
	}

	/** Data of the entity alone. */
	public static CompoundTag saveSingle(Entity entity) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, entity.registryAccess());
		entity.saveWithoutId(output);
		CompoundTag tags = output.buildResult();
		tags.remove(Entity.TAG_PASSENGERS);
		tags.putString(Entity.TAG_ID, EntityType.getKey(entity.getType()).toString());
		return tags;
	}

	/** Data of the entity and everything it rides on. */
	public static CompoundTag save(Entity entity) {
		CompoundTag tags = saveSingle(entity);
		if (entity.getVehicle() != null) {
			tags.put(RIDING, save(entity.getVehicle()));
		}

		return tags;
	}

	/** Creates the entity without its vehicle and without adding it to the world, null if the data is no entity. */
	public static Entity create(CompoundTag tags, Level level) {
		// Monsters can be created in a peaceful world too, like in 1.7.10.
		EntitySpawnRequest request = new EntitySpawnRequest(EntitySpawnReason.LOAD, true);
		Entity entity = EntityType.create(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tags), level, request).orElse(null);
		if (entity != null && level.isClientSide()) {
			// Only for the previews. An entity without an id can't be drawn.
			entity.setId(-1);
		}

		return entity;
	}

	/** The form of the game itself, where the vehicle holds its passengers. */
	public static CompoundTag toPassengers(CompoundTag rider) {
		CompoundTag current = rider.copy();
		while (current.getCompound(RIDING).isPresent()) {
			CompoundTag vehicle = current.getCompoundOrEmpty(RIDING);
			current.remove(RIDING);
			ListTag passengers = vehicle.getListOrEmpty(Entity.TAG_PASSENGERS);
			passengers.addFirst(current);
			vehicle.put(Entity.TAG_PASSENGERS, passengers);
			current = vehicle;
		}

		return current;
	}

	/** The opposite of {@link #toPassengers}, further passengers stay in the data of their vehicle. */
	public static CompoundTag fromPassengers(CompoundTag vehicle) {
		CompoundTag current = vehicle.copy();
		while (!current.getListOrEmpty(Entity.TAG_PASSENGERS).isEmpty()) {
			ListTag passengers = current.getListOrEmpty(Entity.TAG_PASSENGERS);
			CompoundTag rider = passengers.getCompoundOrEmpty(0);
			passengers.removeFirst();
			if (passengers.isEmpty()) {
				current.remove(Entity.TAG_PASSENGERS);
			}

			rider.put(RIDING, current);
			current = rider;
		}

		return current;
	}
}
