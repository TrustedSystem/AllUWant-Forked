package person.mister.auw;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.sdl.SDLMouse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import person.mister.auw.packets.Packets;
import person.mister.auw.tileEntity.GuiEditFlowerPot;
import person.mister.auw.tileEntity.GuiEditTileEntity;

public class BaseMod implements ClientModInitializer {
	private static final Logger LOGGER = LoggerFactory.getLogger("alluwant");
	private static final double REACH = 100.0;
	/** Ids of the 1.7.10 blocks that look like plants. */
	private static final int[] PLANTS = {6, 30, 31, 32, 37, 38, 39, 40, 81, 83};
	public static final KeyMapping key = new KeyMapping("All U Want", InputConstants.KEY_R, KeyMapping.Category.MISC);
	public static boolean debugMode;
	private static boolean pressed;
	/** What the answer of the server opens: 1 is the menu, 2 directly the editor. */
	private static int sentPacket;
	private static BlockHitResult sentHit;
	private static CompoundTag settings = new CompoundTag();
	/** The item history of this session, stored as data because items belong to the world they are from. */
	private static ListTag savedHistory = new ListTag();

	@Override
	public void onInitializeClient() {
		KeyMappingHelper.registerKeyMapping(key);
		Packets.register();
		ClientTickEvents.END_CLIENT_TICK.register(BaseMod::tick);
		ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> loadConfigs());
	}

	/** Unlike the key mapping itself this also works in screens. */
	public static boolean isKeyDown() {
		InputConstants.Key bound = KeyMappingHelper.getBoundKeyOf(key);
		if (bound.getValue() < 0) {
			return false;
		}

		return bound.getType() == InputConstants.Type.MOUSE
			? (SDLMouse.SDL_GetMouseState((java.nio.FloatBuffer)null, null) & 1 << bound.getValue() - 1) != 0
			: InputConstants.isKeyDown(bound.getValue());
	}

	private static void tick(Minecraft mc) {
		if (mc.player == null || !mc.isWindowActive()) {
			return;
		}

		boolean down = isKeyDown();
		if (down && !pressed) {
			press(mc);
		}

		pressed = down;
	}

	private static void press(Minecraft mc) {
		Screen screen = mc.gui.screen();
		if (screen instanceof AbstractContainerScreen<?> container) {
			editSlot(mc, container);
			return;
		}

		if (screen != null) {
			return;
		}

		sentPacket = InputConstants.isKeyDown(InputConstants.KEY_LSHIFT) ? 2 : 1;
		HitResult hit = getEntityMouseOver();
		if (hit instanceof EntityHitResult entityHit) {
			Entity entity = entityHit.getEntity() instanceof EnderDragonPart part ? part.parentMob : entityHit.getEntity();
			while (entity.getFirstPassenger() != null) {
				entity = entity.getFirstPassenger();
			}

			Packets.send(new Packets.PacketGetEntity(entity.getId()));
		} else if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
			BlockPos pos = block.getBlockPos();
			if (debugMode && InputConstants.isKeyDown(InputConstants.KEY_E) && InputConstants.isKeyDown(InputConstants.KEY_T)) {
				placeFlowerPots(mc, pos);
			}

			if (debugMode && InputConstants.isKeyDown(InputConstants.KEY_F)) {
				BlockState state = mc.level.getBlockState(pos);
				mc.player.connection.sendChat(BuiltInRegistries.BLOCK.getId(state.getBlock()) + " " + LegacyData.metadata(state));
				return;
			}

			sentHit = block;
			if (mc.level.getBlockEntity(pos) != null) {
				Packets.send(new Packets.PacketGetTileE(pos));
			} else if (GuiEditTileEntity.isStateOnly(mc.level.getBlockState(pos))) {
				receiveTileEntity(pos, new CompoundTag());
			} else {
				GuiScreen.show(new GuiPickAction(block, null));
			}
		}
	}

	private static void editSlot(Minecraft mc, AbstractContainerScreen<?> screen) {
		CreativeModeInventoryScreen creative = screen instanceof CreativeModeInventoryScreen inventory ? inventory : null;
		if (creative != null && !creative.ignoreTextInput && !creative.searchBox.getValue().isEmpty()) {
			return;
		}

		SlotWidget hovered = screen.getHoveredSlot();
		if (hovered == null) {
			return;
		}

		Slot slot = hovered.slot();
		int index = creative == null ? slot.index : creativeSlotIndex(creative, slot);
		GuiScreen.show(new GuiModifySlot(screen, slot.getItem(), stack -> {
			slot.set(stack.copy());
			if (index >= 0) {
				Packets.send(new Packets.PacketModifySlot(mc.player.containerMenu.containerId, index, stack));
			}
		}));
	}

	/** Slot of the inventory the creative screen shows there, -1 for the item list. */
	private static int creativeSlotIndex(CreativeModeInventoryScreen screen, Slot slot) {
		if (!(slot.container instanceof Inventory)) {
			return -1;
		}

		return screen.isInventoryOpen() ? slot.getContainerSlot() : InventoryMenu.USE_ROW_SLOT_START + slot.getContainerSlot();
	}

	/** Debug help: every plant of 1.7.10 with every metadata in a flower pot. Only the client sees the blocks. */
	private static void placeFlowerPots(Minecraft mc, BlockPos pos) {
		for (int j = 0; j < 16; j++) {
			placeSign(mc, pos.offset(0, 0, j), 4, "metadata:", "" + j);
		}

		for (int i = 0; i < PLANTS.length; i++) {
			for (int j = 0; j < 16; j++) {
				mc.level.setBlock(pos.offset(i + 1, 0, j), GuiEditFlowerPot.potted(LegacyData.item(PLANTS[i], j)), Block.UPDATE_CLIENTS);
			}

			placeSign(mc, pos.offset(i + 1, 0, 16), 0, "Item id:", "" + PLANTS[i]);
		}
	}

	private static void placeSign(Minecraft mc, BlockPos pos, int rotation, String first, String second) {
		mc.level.setBlock(pos, Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, rotation), Block.UPDATE_CLIENTS);
		if (mc.level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
			List<Component> lines = List.of(Component.literal(first), Component.literal(second), Component.empty(), Component.empty());
			sign.setText(new SignText(lines, lines, DyeColor.BLACK, false), SignTextSlot.FRONT);
		}
	}

	/** What the player looks at, also far outside of the normal reach. */
	static HitResult getEntityMouseOver() {
		Entity camera = Minecraft.getInstance().getCameraEntity();
		HitResult block = camera.pick(REACH, 1.0F, false);
		Vec3 eyes = camera.getEyePosition(1.0F);
		Vec3 reach = camera.getViewVector(1.0F).scale(REACH);
		EntityHitResult entity = ProjectileUtil.getEntityHitResult(
			camera,
			eyes,
			eyes.add(reach),
			camera.getBoundingBox().expandTowards(reach).inflate(1.0),
			hit -> true,
			block.getLocation().distanceToSqr(eyes)
		);
		return entity != null ? entity : block;
	}

	public static void receiveEntity(CompoundTag tags, int id) {
		if (sentPacket == 1) {
			GuiScreen.show(new GuiPickAction(tags, id));
		} else if (sentPacket == 2) {
			GuiScreen.show(new GuiPickEntity(null, tags, edited -> Packets.send(new Packets.PacketEntity(edited, id))));
		}

		sentPacket = 0;
	}

	public static void receiveTileEntity(BlockPos pos, CompoundTag tags) {
		if (sentPacket == 1 && sentHit != null) {
			GuiScreen.show(new GuiPickAction(sentHit, tags));
		} else if (sentPacket == 2) {
			GuiEditTileEntity editor = GuiEditTileEntity.forBlock(null, pos, Minecraft.getInstance().level.getBlockState(pos), tags);
			if (editor != null) {
				GuiScreen.show(editor);
			}
		}

		sentPacket = 0;
	}

	private static Path datFile() {
		return FabricLoader.getInstance().getGameDir().resolve("mods").resolve("entedit.dat");
	}

	private static ListTag saveItems(List<ItemStack> items) {
		ListTag list = new ListTag();
		for (ItemStack item : items) {
			ItemStack.CODEC.encodeStart(LegacyData.ops(), item).resultOrPartial(LOGGER::error).ifPresent(list::add);
		}

		return list;
	}

	/** Reads items, the ones this world does not know are added to the unreadable ones. */
	private static List<ItemStack> readItems(ListTag list, ListTag unreadable) {
		List<ItemStack> items = new ArrayList<>();
		for (Tag tag : list) {
			ItemStack.CODEC.parse(LegacyData.ops(), tag).result().ifPresentOrElse(items::add, () -> unreadable.add(tag));
		}

		return items;
	}

	public static void saveConfigs() {
		if (Minecraft.getInstance().level == null) {
			return;
		}

		savedHistory = saveItems(GuiModifySlot.history);
		ListTag itemPages = new ListTag();
		GuiModifySlot.favoritePages.forEach(page -> itemPages.add(saveItems(page)));
		settings.put("favItemsPages", itemPages);
		ListTag entityPages = new ListTag();
		for (List<CompoundTag> page : GuiPickEntity.favoritePages) {
			ListTag entities = new ListTag();
			entities.addAll(page);
			entityPages.add(entities);
		}

		settings.put("favEntitiesPages", entityPages);
		NbtUtils.addCurrentDataVersion(settings);
		try {
			// A crash while writing must not cost the favorites.
			Path temporary = datFile().resolveSibling("entedit.dat.tmp");
			Files.createDirectories(temporary.getParent());
			NbtIo.writeCompressed(settings, temporary);
			Files.move(temporary, datFile(), StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			LOGGER.error("Can't save the favorites", e);
		}
	}

	/** Runs in every world that is joined, because items can only be read with the data of a world. */
	private static void loadConfigs() {
		settings = new CompoundTag();
		try {
			if (Files.exists(datFile())) {
				settings = readFile(datFile());
			}

			Path datFileOld = datFile().resolveSibling("nbtmod.dat");
			if (Files.exists(datFileOld)) {
				settings.merge(readFile(datFileOld));
				Files.move(datFileOld, datFile().resolveSibling("nbtmod.dat.old"), StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (Exception e) {
			LOGGER.error("Can't read the favorites", e);
			keepCopy(datFile(), "entedit.dat.broken");
		}

		ListTag unreadable = new ListTag();
		GuiModifySlot.favoritePages = readPages(settings, "favItemsPages", page -> readItems(page, unreadable));
		GuiModifySlot.favoritePages.getFirst().addAll(readItems(settings.getListOrEmpty("unreadableItems"), unreadable));
		settings.put("unreadableItems", unreadable);
		GuiModifySlot.history = readItems(savedHistory, new ListTag());
		GuiPickEntity.favoritePages = readPages(settings, "favEntitiesPages", page -> new ArrayList<>(page.compoundStream().toList()));
	}

	private static <T> List<List<T>> readPages(CompoundTag tags, String name, Function<ListTag, List<T>> reader) {
		List<List<T>> pages = new ArrayList<>();
		ListTag list = tags.getListOrEmpty(name);
		for (int i = 0; i < list.size(); i++) {
			pages.add(reader.apply(list.getListOrEmpty(i)));
		}

		if (pages.isEmpty()) {
			pages.add(new ArrayList<>());
		}

		return pages;
	}

	private static CompoundTag readFile(Path file) throws IOException {
		CompoundTag tags = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
		int version = NbtUtils.getDataVersion(tags, LegacyData.VERSION);
		if (tags.contains("favItems")) {
			ListTag pages = new ListTag();
			pages.add(tags.getListOrEmpty("favItems"));
			tags.put("favItemsPages", pages);
			tags.remove("favItems");
		}

		if (version < LegacyData.currentVersion() && !tags.isEmpty()) {
			keepCopy(file, file.getFileName() + ".v" + version);
			upgradePages(tags, "favItemsPages", item -> LegacyData.upgradeItem(item, version));
			upgradePages(tags, "favEntitiesPages", entity -> LegacyData.upgradeEntity(entity, version));
			ListTag unreadable = upgradeList(tags.getListOrEmpty("unreadableItems"), item -> LegacyData.upgradeItem(item, version));
			tags.put("unreadableItems", unreadable);
		}

		return tags;
	}

	private static ListTag upgradeList(ListTag list, UnaryOperator<CompoundTag> upgrade) {
		ListTag upgraded = new ListTag();
		list.compoundStream().map(upgrade).forEach(upgraded::add);
		return upgraded;
	}

	private static void upgradePages(CompoundTag tags, String name, UnaryOperator<CompoundTag> upgrade) {
		ListTag pages = tags.getListOrEmpty(name);
		for (int i = 0; i < pages.size(); i++) {
			pages.set(i, upgradeList(pages.getListOrEmpty(i), upgrade));
		}
	}

	private static void keepCopy(Path file, String name) {
		try {
			Files.copy(file, file.resolveSibling(name), StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			LOGGER.error("Can't back up {}", file, e);
		}
	}

	/** Rounds to a number of decimals the text always has. */
	public static String round(double number, int places) {
		if (!(Math.abs(number) < 1.0E15)) {
			return "" + number;
		}

		double power = Math.pow(10.0, places);
		String text = BigDecimal.valueOf((long)((number + 0.5) * power) / power - 0.5 + Math.pow(10.0, -places - 1)).toPlainString();
		int point = text.indexOf('.');
		return point == -1 ? text : text.substring(0, Math.min(text.length(), point + places + 1));
	}
}
