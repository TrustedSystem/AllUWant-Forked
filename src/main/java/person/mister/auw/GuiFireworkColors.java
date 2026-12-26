package person.mister.auw;

import static person.mister.auw.Draw.*;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.component.FireworkExplosion;

/** Editor of one explosion, the shared part of the firework star and the firework rocket screen. */
abstract class GuiFireworkColors extends GuiWithTextBoxes {
	private static final int[] DYE_COLORS = {
		1973019, 11743532, 3887386, 5320730, 2437522, 8073150, 2651799, 11250603,
		4408131, 14188952, 4312372, 14602026, 6719955, 12801229, 15435844, 15790320
	};
	protected static final int RED = DYE_COLORS[1];
	private static final String[] TYPES = {"Small Ball", "Large Ball", "Star", "Creeper", "Burst"};
	protected final List<Integer> colors = new ArrayList<>();
	protected final List<Integer> fadeColors = new ArrayList<>();
	protected boolean formatError;
	protected int addX;
	protected int addY;
	private GuiScrollBox colorBox;
	private GuiScrollBox fadeColorBox;
	protected GuiNamedTextField color;
	private int type;
	private boolean trail;
	private boolean flicker;

	protected void setExplosion(FireworkExplosion explosion) {
		type = explosion.shape().getId();
		trail = explosion.hasTrail();
		flicker = explosion.hasTwinkle();
		colors.clear();
		colors.addAll(explosion.colors());
		fadeColors.clear();
		fadeColors.addAll(explosion.fadeColors());
	}

	protected FireworkExplosion getExplosion() {
		return new FireworkExplosion(FireworkExplosion.Shape.values()[type], new IntArrayList(colors), new IntArrayList(fadeColors), trail, flicker);
	}

	protected void addExplosionButtons(int trailY, int trailWidth, int flickerY, int flickerWidth) {
		buttonList.add(new GuiButton(7203, addX + 155, addY, 55, 20, ""));
		buttonList.add(new GuiButton(7204, addX + 155, addY + trailY, trailWidth, 20, ""));
		buttonList.add(new GuiButton(7205, addX + 155, addY + flickerY, flickerWidth, 20, ""));
	}

	@Override
	public void initGui() {
		super.initGui();
		addX = width / 2 - 160;
		addY = height / 2 - 120;
		buttonList.add(new GuiButton(7200, addX + 180, height - 20 - addY, 100, 20, "Save"));
		colorBox = new ColorBox(addX + 5, addY + 10, colors);
		fadeColorBox = new ColorBox(addX + 80, addY + 10, fadeColors);
		color = new GuiNamedTextField(addX + 15, height - addY - 13, 50, 10, "Color in Hex");
		textFields.add(color);
		color.setText("0");
		buttonList.add(new GuiButton(7210, addX + 75, addY + 140, 55, 20, "Add Color"));
		buttonList.add(new GuiButton(7211, addX + 75, addY + 165, 82, 20, "Add Fade Color"));
		buttonList.add(new GuiButton(7212, addX + 75, addY + 190, 75, 20, "Remove Color"));
		buttonList.add(new GuiButton(7213, addX + 75, addY + 215, 100, 20, "Remove Fade Color"));
	}

	/** Has to run after every change of the explosion. */
	protected void updateButtons() {
		colorBox.numElements = colors.size();
		fadeColorBox.numElements = fadeColors.size();
		getButtonFromId(7203).displayString = TYPES[type];
		getButtonFromId(7204).displayString = trail ? "Trail" : "No Trail";
		getButtonFromId(7205).displayString = flicker ? "Flicker" : "No Flicker";
		getButtonFromId(7212).enabled = !colors.isEmpty();
		getButtonFromId(7213).enabled = !fadeColors.isEmpty();
	}

	private void addColor(List<Integer> list, GuiScrollBox box) {
		try {
			list.add(Integer.parseInt(color.getText(), 16));
			box.add();
			formatError = false;
		} catch (NumberFormatException e) {
			formatError = true;
		}
	}

	private static void removeColor(List<Integer> list, GuiScrollBox box) {
		if (box.selected >= 0 && box.selected < list.size()) {
			list.remove(box.selected);
			box.remove();
		}
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		switch (button.id) {
			case 7203 -> type = (type + 1) % TYPES.length;
			case 7204 -> trail = !trail;
			case 7205 -> flicker = !flicker;
			case 7210 -> addColor(colors, colorBox);
			case 7211 -> addColor(fadeColors, fadeColorBox);
			case 7212 -> removeColor(colors, colorBox);
			case 7213 -> removeColor(fadeColors, fadeColorBox);
			default -> {
			}
		}

		updateButtons();
		super.actionPerformed(button);
	}

	@Override
	protected void mouseClicked(int x, int y, int button) {
		super.mouseClicked(x, y, button);
		colorBox.mouseClick(x, y);
		fadeColorBox.mouseClick(x, y);
		if (x < addX + 70 && x > addX + 10 && y < addY + 210 && y > addY + 150) {
			color.setText(Integer.toHexString(DYE_COLORS[(x - (addX + 10)) / 15 + (y - (addY + 150)) / 15 * 4]));
		}
	}

	@Override
	public void drawScreen(int x, int y, float partial) {
		drawCenteredString("Fade Colors", 115 + addX, 1 + addY, 16777215);
		drawCenteredString("Colors", 40 + addX, 1 + addY, 16777215);
		drawCenteredString("Pick a Color:", 40 + addX, 140 + addY, 16777215);
		for (int i = 0; i < 16; i++) {
			int left = addX + 10 + 15 * (i % 4);
			int top = addY + 150 + 15 * (i / 4);
			drawRect(left, top, left + 15, top + 15, DYE_COLORS[i] | 0xFF000000);
		}

		try {
			drawRect(addX + 9, addY + 225, addX + 71, addY + 239, Integer.parseInt(color.getText(), 16) | 0xFF000000);
		} catch (NumberFormatException e) {
			// No preview until the colour is complete.
		}

		if (formatError) {
			drawCenteredString("FORMAT", width / 2 + 15, height - addY - 110, 16755370);
			drawCenteredString("ERROR", width / 2 + 15, height - addY - 100, 16755370);
		}

		super.drawScreen(x, y, partial);
		colorBox.draw(x, y);
		colorBox.update(x, y);
		fadeColorBox.draw(x, y);
		fadeColorBox.update(x, y);
	}

	private static class ColorBox extends GuiScrollBox {
		private final List<Integer> colors;

		ColorBox(int x, int y, List<Integer> colors) {
			super(x, y, 70, 128, colors.size(), 45, 15);
			this.colors = colors;
			this.selected = 0;
		}

		@Override
		public void drawElement(int index, int xOffset, int yOffset) {
			int color = colors.get(index);
			int left = xPosition + xOffset;
			int top = yPosition + yOffset;
			drawRect(left + 1, top - 1, left + xWidth - 21, top + elementHeight + 1, color | 0xFF000000);
			String text = ChatFormatting.DARK_RED + Integer.toHexString((color & 0xFF0000) >> 16)
				+ " " + ChatFormatting.DARK_GREEN + Integer.toHexString((color & 0xFF00) >> 8)
				+ ChatFormatting.DARK_BLUE + " " + Integer.toHexString(color & 0xFF);
			drawString(text, left + 2, top + 3, -1);
		}

		@Override
		public void moveElement(int from, int to) {
			colors.add(to, colors.remove(from));
		}
	}
}
