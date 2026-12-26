package person.mister.auw;

import static person.mister.auw.Draw.*;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Unit;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackLinkedSet;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.saveddata.maps.MapId;

public class GuiModifySlot extends GuiWithTextBoxes {
	private static final int ITEMS_PER_PAGE = 72;
	private static final int MAX_BOOK_PAGE = WritableBookContent.PAGE_EDIT_LENGTH;
	public static List<List<ItemStack>> favoritePages = new ArrayList<>(List.of(new ArrayList<>()));
	public static List<ItemStack> history = new ArrayList<>();

	/** An entry of the item list. Variants of one item differ in their data, like the subtypes of 1.7.10. */
	private record ListItem(ItemStack stack, boolean variant, String tooltip) {
	}

	private final Screen parent;
	private final Consumer<ItemStack> save;
	private final List<ListItem> allItems = new ArrayList<>();
	private List<ListItem> items = new ArrayList<>();
	private ItemStack stack;
	/** Keeps the data this screen has no field for. */
	private ItemStack template;
	private int addX;
	private int addY;
	private GuiNamedTextField id;
	private GuiNamedTextField count;
	private GuiNamedTextField damage;
	private GuiNamedTextField name;
	private GuiNamedTextField color;
	private GuiNamedTextField repairCost;
	private GuiNamedTextField lore;
	private GuiNamedTextField playerHead;
	private GuiNamedTextField flight;
	private GuiNamedTextField author;
	private GuiNamedTextField title;
	private GuiNamedTextField search;
	private GuiButton leftButton;
	private GuiButton rightButton;
	private final List<Component> loreArray = new ArrayList<>();
	private int loreLine;
	/** Position in the item list of the first shown item, the list starts at 1. */
	private int chooseItemIndex = 1;
	private boolean unbreakable;
	private Boolean glint;
	private ItemEnchantments enchants;
	private ItemEnchantments bookEnchants;
	private List<MobEffectInstance> potions;
	private List<FireworkExplosion> explosions;
	private FireworkExplosion explosion;
	/** Null as long as the item has its normal attributes. */
	private ItemAttributeModifiers modifiers;
	private GuiScrollBox favoriteBox;
	private int favPageIndex;
	private boolean isHistory;
	/** The key that opened the screen must not type into the search field while it is still held. */
	private boolean openKeyHeld = true;

	public GuiModifySlot(Screen parent, ItemStack stack, Consumer<ItemStack> save) {
		this.parent = parent;
		this.save = save;
		load(stack);
		listAllItems();
		mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
	}

	private void load(ItemStack loaded) {
		stack = loaded.copy();
		template = loaded.copy();
		glint = stack.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
		enchants = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
		bookEnchants = stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
		potions = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).customEffects();
		explosions = stack.getOrDefault(DataComponents.FIREWORKS, new Fireworks(1, List.of())).explosions();
		explosion = stack.get(DataComponents.FIREWORK_EXPLOSION);
		setModifiers(stack.get(DataComponents.ATTRIBUTE_MODIFIERS));
	}

	private void setModifiers(ItemAttributeModifiers changed) {
		modifiers = changed == null || changed.equals(stack.getPrototype().get(DataComponents.ATTRIBUTE_MODIFIERS)) ? null : changed;
	}

	private void listAllItems() {
		CreativeModeTabs.tryRebuildTabContents(mc.player.connection.enabledFeatures(), true, mc.level.registryAccess());
		Map<Item, Set<ItemStack>> variants = new HashMap<>();
		for (CreativeModeTab tab : CreativeModeTabs.allTabs()) {
			if (tab.getType() == CreativeModeTab.Type.CATEGORY) {
				for (ItemStack shown : tab.getDisplayItems()) {
					variants.computeIfAbsent(shown.getItem(), item -> ItemStackLinkedSet.createTypeAndComponentsSet()).add(shown);
				}
			}
		}

		for (Item item : BuiltInRegistries.ITEM) {
			Set<ItemStack> found = variants.getOrDefault(item, Set.of());
			if (found.size() > 1) {
				found.forEach(variant -> allItems.add(new ListItem(variant, true, tooltip(variant))));
			} else if (item != Items.AIR) {
				ItemStack normal = new ItemStack(item);
				allItems.add(new ListItem(normal, false, tooltip(normal)));
			}
		}
	}

	private String tooltip(ItemStack listed) {
		StringBuilder text = new StringBuilder();
		getTooltipFromItem(mc, listed).forEach(line -> text.append(line.getString()).append('\n'));
		return text.toString().toLowerCase(Locale.ROOT);
	}

	private static String itemId(ItemStack stack) {
		return LegacyData.name(BuiltInRegistries.ITEM, stack.getItem());
	}

	private static boolean hasPotion(ItemStack stack) {
		return stack.getPrototype().has(DataComponents.POTION_CONTENTS);
	}

	/** The number that was the damage value: the potion, the map or the used durability. */
	private static int damageOf(ItemStack stack) {
		if (hasPotion(stack)) {
			Optional<Holder<Potion>> potion = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).potion();
			return potion.map(holder -> BuiltInRegistries.POTION.getId(holder.value())).orElse(-1);
		}

		MapId map = stack.get(DataComponents.MAP_ID);
		return map != null ? map.id() : stack.getDamageValue();
	}

	private GuiNamedTextField addField(int x, int y, int fieldWidth, String label) {
		GuiNamedTextField field = new GuiNamedTextField(x + addX, y + addY, fieldWidth, 10, label);
		textFields.add(field);
		return field;
	}

	@Override
	public void initGui() {
		super.initGui();
		addX = width / 2 - 160;
		addY = height / 2 - 120;
		int[] bitWidths = {14, 14, 14, 14, 19, 19, 19, 24, 24, 24, 34, 34, 34, 34, 39, 14};
		int bitX = 105;
		for (int i = 0; i < bitWidths.length; i++) {
			if (i == 10) {
				bitX = 105;
			}

			buttonList.add(new GuiButton(9000 + i, bitX + addX, (i < 10 ? 177 : 198) + addY, bitWidths[i], 20, ""));
			bitX += bitWidths[i] + 1;
		}

		colorButton(width - addX - 20, height - addY - 52);
		buttonList.add(new GuiButton(5999, 125 + addX, height - addY - 21, 50, 20, "Save"));
		buttonList.add(new GuiButton(5998, 180 + addX, height - addY - 21, 50, 20, "Cancel"));
		buttonList.add(new GuiButton(5990, 115 + addX, addY + 73, 55, 11, ""));
		leftButton = new GuiButtonMoreItems(5997, 5 + addX, height - addY - 13, false);
		rightButton = new GuiButtonMoreItems(5996, 85 + addX, height - addY - 13, true);
		buttonList.add(leftButton);
		buttonList.add(rightButton);
		// Item ids are names now, so this field got a part of the space of the count.
		id = addField(25, 13, 60, "Item ID:");
		count = addField(90, 13, 25, "Count:");
		damage = addField(120, 13, 50, "Damage:");
		name = addField(105, 37, 65, "Item Name:");
		color = addField(175, 37, 70, "Armor Color:");
		repairCost = addField(105, 61, 65, "Repair Cost:");
		lore = addField(200, 13, 100, "");
		playerHead = addField(175, 37, 70, "Head Name");
		playerHead.setMaxLength(16);
		flight = addField(175, 37, 70, "Flight Duration");
		author = addField(175, 37, 70, "Author");
		title = addField(175, 61, 70, "Title");
		title.setMaxLength(WrittenBookContent.TITLE_MAX_LENGTH);
		fillFields();
		buttonList.add(new GuiButton(5983, 250 + addX, 40 + addY, 72, 13, unbreakable ? "Unbreakable" : "Breakable"));
		buttonList.add(new GuiButton(5992, 250 + addX, 54 + addY, 72, 13, "Enchantments"));
		buttonList.add(new GuiButton(5984, 250 + addX, 68 + addY, 72, 13, "Attributes"));
		buttonList.add(new GuiButton(5991, 173 + addX, 55 + addY, 77, 20, ""));
		buttonList.add(new GuiButtonMoreItems(5995, 176 + addX, 8 + addY, false));
		buttonList.add(new GuiButtonMoreItems(5994, 300 + addX, 8 + addY, true));
		buttonList.add(new GuiButton(5993, 250 + addX, 25 + addY, 72, 12, "Remove Line"));
		favoriteBox = new GuiScrollBox(addX + 105, addY + 85, 155, 90, 0, 19, 20) {
			@Override
			public void drawElement(int index, int xOffset, int yOffset) {
				drawStack(shownFavorites().get(index), xPosition + xOffset + 4, yPosition + yOffset + 2, g.mouseX(), g.mouseY(), true, true);
			}

			@Override
			public void moveElement(int from, int to) {
				shownFavorites().add(to, shownFavorites().remove(from));
			}
		};
		favoriteBox.selected = 0;
		buttonList.add(new GuiButton(5989, 271 + addX, 85 + addY, 30, 20, "Add"));
		buttonList.add(new GuiButton(5988, 271 + addX, 107 + addY, 40, 20, "Delete"));
		buttonList.add(new GuiButton(5987, 271 + addX, 129 + addY, 30, 20, "Use"));
		buttonList.add(new GuiButtonMoreItems(5986, 271 + addX, addY + 155, false));
		buttonList.add(new GuiButtonMoreItems(5985, 291 + addX, addY + 155, true));
		search = new GuiNamedTextField(addX + 30, height - addY - 10, 50, 10, "Search", 0, 2);
		textFields.add(search);
		// Closing the screen removes empty pages from the end.
		favPageIndex = Math.min(favPageIndex, favoritePages.size() - 1);
		updateFavorites();
		updateSlot();
	}

	private void fillFields() {
		loreArray.clear();
		loreArray.addAll(stack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines());
		if (loreArray.isEmpty()) {
			loreArray.add(Component.empty());
		}

		loreLine = 1;
		lore.setText(loreArray.getFirst().getString());
		unbreakable = stack.has(DataComponents.UNBREAKABLE);
		if (stack.isEmpty()) {
			return;
		}

		id.setText(itemId(stack));
		count.setText("" + stack.getCount());
		damage.setText("" + damageOf(stack));
		Component customName = stack.get(DataComponents.CUSTOM_NAME);
		name.setText(customName == null ? "" : customName.getString());
		int cost = stack.getOrDefault(DataComponents.REPAIR_COST, 0);
		repairCost.setText(cost == 0 ? "" : "" + cost);
		DyedItemColor dye = stack.get(DataComponents.DYED_COLOR);
		color.setText(dye == null ? "" : Integer.toHexString(dye.rgb()));
		ResolvableProfile profile = stack.get(DataComponents.PROFILE);
		playerHead.setText(profile == null ? "" : profile.name().orElse(""));
		Fireworks fireworks = stack.get(DataComponents.FIREWORKS);
		flight.setText(fireworks == null ? "" : "" + fireworks.flightDuration());
		WrittenBookContent book = stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
		author.setText(book == null ? "" : book.author());
		title.setText(book == null ? "" : book.title().raw());
	}

	private List<ItemStack> shownFavorites() {
		return isHistory ? history : favoritePages.get(favPageIndex);
	}

	private void updateFavorites() {
		favoriteBox.numElements = shownFavorites().size();
		favoriteBox.selected = Math.clamp(favoriteBox.selected, 0, Math.max(0, favoriteBox.numElements - 1));
		getButtonFromId(5990).displayString = isHistory ? "History" : "Favorites";
		getButtonFromId(5988).enabled = !shownFavorites().isEmpty();
		getButtonFromId(5987).enabled = !shownFavorites().isEmpty();
		getButtonFromId(5986).enabled = !isHistory && favPageIndex > 0;
		getButtonFromId(5985).enabled = !isHistory;
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		super.actionPerformed(button);
		switch (button.id) {
			case 5999 -> {
				updateSlot();
				if (!stack.isEmpty()) {
					history.addFirst(stack.copy());
				}

				save.accept(stack);
				show(parent);
			}
			case 5998 -> show(parent);
			case 5997 -> chooseItemIndex -= ITEMS_PER_PAGE;
			case 5996 -> chooseItemIndex += ITEMS_PER_PAGE;
			case 5995 -> {
				if (loreLine > 1) {
					storeLoreLine();
					loreLine--;
					lore.setText(loreArray.get(loreLine - 1).getString());
				}
			}
			case 5994 -> {
				storeLoreLine();
				if (loreLine >= loreArray.size()) {
					loreArray.add(Component.empty());
				}

				loreLine++;
				lore.setText(loreArray.get(loreLine - 1).getString());
			}
			case 5993 -> {
				if (loreArray.size() > 1) {
					loreArray.remove(loreLine - 1);
					loreLine = Math.min(loreLine, loreArray.size());
					lore.setText(loreArray.get(loreLine - 1).getString());
				}
			}
			case 5992 -> show(new GuiChooseEnchantment(enchants, !enchants.isEmpty() || Boolean.TRUE.equals(glint), this, (chosen, glow) -> {
				enchants = chosen;
				if (chosen.isEmpty() && glow) {
					glint = true;
				} else if (Boolean.TRUE.equals(glint)) {
					glint = null;
				}
			}));
			case 5991 -> openItemScreen();
			case 5990 -> {
				isHistory = !isHistory;
				updateFavorites();
			}
			case 5989 -> {
				if (!stack.isEmpty()) {
					shownFavorites().add(stack.copy());
					updateFavorites();
				}
			}
			case 5988 -> {
				ItemStack deleted = shownFavorites().remove(favoriteBox.selected);
				if (!isHistory) {
					history.addFirst(deleted);
				}

				updateFavorites();
			}
			case 5987 -> {
				load(shownFavorites().get(favoriteBox.selected));
				buttonList.clear();
				initGui();
			}
			case 5986 -> {
				if (favPageIndex == favoritePages.size() - 1 && favoritePages.getLast().isEmpty()) {
					favoritePages.removeLast();
				}

				favPageIndex--;
				favoriteBox.selected = 0;
				updateFavorites();
			}
			case 5985 -> {
				favPageIndex++;
				if (favPageIndex == favoritePages.size()) {
					favoritePages.add(new ArrayList<>());
				}

				favoriteBox.selected = 0;
				updateFavorites();
			}
			case 5984 -> {
				ItemAttributeModifiers current = modifiers != null
					? modifiers
					: stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
				show(new GuiChooseAttributes(current, this, this::setModifiers));
			}
			case 5983 -> {
				unbreakable = !unbreakable;
				button.displayString = unbreakable ? "Unbreakable" : "Breakable";
			}
			default -> {
				if (button.id >= 9000 && button.id <= 9015) {
					damage.setText("" + (short)(damageBits() ^ 1 << button.id - 9000));
				}
			}
		}
	}

	/** Opens the editor of the data only this kind of item has. */
	private void openItemScreen() {
		if (stack.is(Items.ENCHANTED_BOOK)) {
			show(new GuiChooseEnchantment(bookEnchants, !bookEnchants.isEmpty(), this, (chosen, glow) -> bookEnchants = chosen));
		} else if (stack.is(Items.FIREWORK_STAR)) {
			show(new GuiChooseFireworkStar(explosion, this, chosen -> explosion = chosen));
		} else if (hasPotion(stack)) {
			show(new GuiChoosePotions(potions, this, chosen -> potions = List.copyOf(chosen)));
		} else if (stack.is(Items.FIREWORK_ROCKET)) {
			show(new GuiChooseFireworks(explosions, this, chosen -> explosions = List.copyOf(chosen)));
		}
	}

	private void storeLoreLine() {
		loreArray.set(loreLine - 1, text(lore.getText(), loreArray.get(loreLine - 1)));
	}

	/** Keeps the formatting of a text that was not changed. */
	private static Component text(String text, Component original) {
		return original != null && original.getString().equals(text) ? original : Component.literal(text);
	}

	private boolean hasFocus() {
		return textFields.stream().anyMatch(GuiNamedTextField::isFocused);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (!hasFocus()) {
			if (openKeyHeld) {
				return true;
			}

			search.setFocused(true);
		}

		return super.charTyped(event);
	}

	@Override
	protected void keyTyped(char character, int key) {
		if (key == InputConstants.KEY_ESCAPE) {
			show(parent);
			return;
		}

		updateSlot();
	}

	@Override
	protected void mouseClicked(int x, int y, int button) {
		super.mouseClicked(x, y, button);
		if (mc.gui.screen() != this) {
			return;
		}

		int column = Math.floorDiv(x - addX - 4, 16);
		int row = Math.floorDiv(y - addY - 27, 16);
		int index = chooseItemIndex - 1 + column * 12 + row;
		if (column >= 0 && column < 6 && row >= 0 && row < 12 && index < items.size()) {
			chooseItem(items.get(index));
		} else if (x > addX + 2 && x < addX + 19 && y > addY + 7 && y < addY + 24 && !stack.isEmpty() && isShiftDown()) {
			count.setText(stack.getCount() == 64 ? "1" : "64");
		}

		updateSlot();
		favoriteBox.mouseClick(x, y);
	}

	private void chooseItem(ListItem item) {
		id.setText(itemId(item.stack));
		if (count.getText().isEmpty() || isShiftDown()) {
			count.setText(isShiftDown() ? "64" : "1");
		}

		if (item.variant) {
			damage.setText("" + damageOf(item.stack));
		} else if (parseOr(damage.getText(), null) == null) {
			damage.setText("0");
		}

		if (item.variant || !item.stack.is(template.getItem())) {
			template = item.stack.copy();
		}
	}

	private static boolean isShiftDown() {
		return InputConstants.isKeyDown(InputConstants.KEY_LSHIFT) || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT);
	}

	private static Integer parseOr(String number, Integer other) {
		try {
			return Integer.valueOf(number);
		} catch (NumberFormatException e) {
			return other;
		}
	}

	private int damageBits() {
		int value = parseOr(damage.getText(), 0);
		return value == (short)value ? value : 0;
	}

	private void updateItemList() {
		String key = search.getText().toLowerCase(Locale.ROOT);
		items = allItems.stream().filter(item -> item.tooltip.contains(key)).toList();
		while (chooseItemIndex > items.size() && chooseItemIndex != 1) {
			chooseItemIndex -= ITEMS_PER_PAGE;
		}

		leftButton.enabled = chooseItemIndex != 1;
		rightButton.enabled = chooseItemIndex + ITEMS_PER_PAGE <= items.size();
	}

	/** The item of the id field without the data of the other fields. Numbers are item ids of 1.7.10. */
	private ItemStack baseStack() {
		ItemStack base = LegacyData.item(id.getText(), parseOr(damage.getText(), 0));
		return parseOr(id.getText().trim(), null) == null && !template.isEmpty() && template.is(base.getItem()) ? template.copy() : base;
	}

	/** Builds the stack out of the fields, it is empty as long as one of them is wrong. */
	private void updateSlot() {
		storeLoreLine();
		if (!playerHead.getText().isEmpty() && playerHead.isVisible()) {
			id.setText(itemId(new ItemStack(Items.PLAYER_HEAD)));
		}

		ItemStack base = baseStack();
		try {
			stack = base.isEmpty() ? ItemStack.EMPTY : buildStack(base.copy());
		} catch (NumberFormatException e) {
			stack = ItemStack.EMPTY;
		}

		// Data that can't be saved would delete the item or its whole container later.
		if (!stack.isEmpty() && ItemStack.CODEC.encodeStart(LegacyData.ops(), stack).isError()) {
			stack = ItemStack.EMPTY;
		}

		updateTextBoxes(base);
		updateItemList();
		for (int i = 0; i < 16; i++) {
			String text = i == 15 ? "-" : "" + (1 << i);
			getButtonFromId(9000 + i).displayString = (damageBits() & 1 << i) != 0 ? "§2" + text : text;
		}

		lore.aboveText = "Lore Line " + loreLine + "/" + loreArray.size();
	}

	private ItemStack buildStack(ItemStack built) {
		built.setCount(Integer.parseInt(count.getText()));
		if (built.isEmpty()) {
			throw new NumberFormatException("A stack needs at least one item");
		}

		int damageValue = Integer.parseInt(damage.getText());
		boolean legacyId = parseOr(id.getText().trim(), null) != null;
		if (hasPotion(built)) {
			PotionContents contents = built.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
			Optional<Holder<Potion>> potion = legacyId
				? contents.potion()
				: BuiltInRegistries.POTION.get(damageValue).map(holder -> holder);
			built.set(DataComponents.POTION_CONTENTS, new PotionContents(potion, contents.customColor(), potions, contents.customName()));
		} else if (built.is(Items.FILLED_MAP)) {
			built.set(DataComponents.MAP_ID, new MapId(damageValue));
		} else if (built.isDamageableItem()) {
			built.setDamageValue(damageValue);
		}

		setOrRemove(built, DataComponents.CUSTOM_NAME, name.getText().isEmpty() ? null : text(name.getText(), template.get(DataComponents.CUSTOM_NAME)));
		setOrRemove(built, DataComponents.UNBREAKABLE, unbreakable ? Unit.INSTANCE : null);
		setOrRemove(built, DataComponents.REPAIR_COST, repairCost.getText().isEmpty() ? null : (Integer)Integer.parseInt(repairCost.getText()));
		if (built.is(ItemTags.CAULDRON_CAN_REMOVE_DYE)) {
			setOrRemove(built, DataComponents.DYED_COLOR, color.getText().isEmpty() ? null : new DyedItemColor(Integer.parseInt(color.getText(), 16)));
		}

		boolean hasLore = loreArray.size() > 1 || !loreArray.getFirst().getString().isEmpty();
		if (hasLore && loreArray.size() > ItemLore.MAX_LINES) {
			throw new NumberFormatException("Too many lore lines");
		}

		setOrRemove(built, DataComponents.LORE, hasLore ? new ItemLore(List.copyOf(loreArray)) : null);
		setOrRemove(built, DataComponents.ENCHANTMENTS, enchants.isEmpty() ? null : enchants);
		setOrRemove(built, DataComponents.STORED_ENCHANTMENTS, bookEnchants.isEmpty() ? null : bookEnchants);
		setOrRemove(built, DataComponents.ENCHANTMENT_GLINT_OVERRIDE, glint);
		setOrRemove(built, DataComponents.ATTRIBUTE_MODIFIERS, modifiers);
		if (built.is(Items.FIREWORK_ROCKET)) {
			built.set(DataComponents.FIREWORKS, new Fireworks(flight.getText().isEmpty() ? 1 : Integer.parseInt(flight.getText()), explosions));
		} else if (built.is(Items.FIREWORK_STAR)) {
			setOrRemove(built, DataComponents.FIREWORK_EXPLOSION, explosion);
		} else if (built.is(Items.PLAYER_HEAD)) {
			ResolvableProfile profile = built.get(DataComponents.PROFILE);
			if (!playerHead.getText().equals(profile == null ? "" : profile.name().orElse(""))) {
				setOrRemove(built, DataComponents.PROFILE, playerHead.getText().isEmpty() ? null : ResolvableProfile.createUnresolved(playerHead.getText()));
			}
		} else if (built.is(Items.WRITTEN_BOOK)) {
			setWrittenBook(built);
		} else if (built.is(Items.WRITABLE_BOOK)) {
			WrittenBookContent written = template.get(DataComponents.WRITTEN_BOOK_CONTENT);
			if (written != null) {
				List<Filterable<String>> pages = written.pages().stream().limit(WritableBookContent.MAX_PAGES).map(page -> {
					String text = page.raw().getString();
					return Filterable.passThrough(text.substring(0, Math.min(text.length(), MAX_BOOK_PAGE)));
				}).toList();
				built.set(DataComponents.WRITABLE_BOOK_CONTENT, new WritableBookContent(pages));
			}
		}

		return built;
	}

	private void setWrittenBook(ItemStack built) {
		WrittenBookContent content = built.getOrDefault(DataComponents.WRITTEN_BOOK_CONTENT, WrittenBookContent.EMPTY);
		WritableBookContent writable = template.get(DataComponents.WRITABLE_BOOK_CONTENT);
		List<Filterable<Component>> pages = writable == null
			? content.pages()
			: writable.pages().stream().map(page -> Filterable.passThrough((Component)Component.literal(page.raw()))).toList();
		Filterable<String> bookTitle = content.title().raw().equals(title.getText()) ? content.title() : Filterable.passThrough(title.getText());
		built.set(
			DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(bookTitle, author.getText(), content.generation(), pages, content.resolved())
		);
	}

	/** Null gives the item back what it has normally. */
	private static <T> void setOrRemove(ItemStack stack, DataComponentType<T> type, T value) {
		stack.set(type, value != null ? value : stack.getPrototype().get(type));
	}

	private static void setShown(GuiNamedTextField field, boolean shown) {
		field.setVisible(shown);
		field.setEnabled(shown);
		if (!shown && field.isFocused()) {
			field.setFocused(false);
		}
	}

	private void updateTextBoxes(ItemStack item) {
		setShown(playerHead, item.is(ItemTags.SKULLS));
		setShown(color, item.is(ItemTags.CAULDRON_CAN_REMOVE_DYE));
		setShown(flight, item.is(Items.FIREWORK_ROCKET));
		setShown(author, item.is(Items.WRITTEN_BOOK));
		setShown(title, item.is(Items.WRITTEN_BOOK));
		GuiButton special = getButtonFromId(5991);
		special.displayString = item.is(Items.ENCHANTED_BOOK) ? "Book Enchants"
			: item.is(Items.FIREWORK_STAR) ? "Firework Star"
			: hasPotion(item) ? "Custom Potions"
			: item.is(Items.FIREWORK_ROCKET) ? "Fireworks"
			: "";
		special.visible = !special.displayString.isEmpty();
		special.enabled = special.visible;
	}

	/** The stack as the list shows it: 64 items while shift is held and with the entered damage. */
	private ItemStack listed(ListItem item) {
		ItemStack shown = item.stack.copyWithCount(isShiftDown() ? 64 : 1);
		if (!item.variant && shown.isDamageableItem()) {
			shown.setDamageValue(parseOr(damage.getText(), 0));
		}

		return shown;
	}

	@Override
	public void drawScreen(int x, int y, float partial) {
		openKeyHeld &= BaseMod.isKeyDown();
		if (!hasFocus()) {
			listenForText();
		}

		if (BaseMod.debugMode) {
			drawRect(addX, addY, width - addX, height - addY, -2005401788);
		}

		drawSprite("container/slot", 1 + addX, 6 + addY, 18, 18);
		favoriteBox.draw(x, y);
		favoriteBox.update(x, y);
		drawString(isHistory ? "Page 1/1" : "Page " + (favPageIndex + 1) + "/" + favoritePages.size(), addX + 175, addY + 75, 16777215);
		for (int i = 0; i < ITEMS_PER_PAGE && chooseItemIndex - 1 + i < items.size(); i++) {
			drawStack(listed(items.get(chooseItemIndex - 1 + i)), 3 + i / 12 * 16 + addX, 26 + i % 12 * 16 + addY, x, y, false, true);
		}

		if (!stack.isEmpty()) {
			drawStack(stack, 2 + addX, 7 + addY, x, y, false, true);
		}

		super.drawScreen(x, y, partial);
	}

	@Override
	public void removed() {
		super.removed();
		while (favoritePages.size() > 1 && favoritePages.getLast().isEmpty()) {
			favoritePages.removeLast();
		}

		BaseMod.saveConfigs();
	}
}
