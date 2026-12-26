package person.mister.auw;

import java.nio.FloatBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.sdl.SDLMouse;

/** The 1.7.10 style drawing calls the screens are written against, on top of the graphics of the current frame. */
public final class Draw {
	private static final int FULL_BRIGHT = 15728880;
	/** Graphics of the frame being drawn, set by {@link GuiScreen}. */
	public static GuiGraphicsExtractor g;
	/** Mouse wheel notches since the last frame, positive is up. */
	static int wheel;

	private Draw() {
	}

	/** Asks SDL, because the release of a button can go to another screen. */
	public static boolean isMouseDown() {
		return (SDLMouse.SDL_GetMouseState((FloatBuffer)null, null) & 1) != 0;
	}

	public static Font font() {
		return Minecraft.getInstance().font;
	}

	/** Colours without alpha are opaque, like in the old font renderer. */
	private static int opaque(int color) {
		return (color & 0xFC000000) == 0 ? color | 0xFF000000 : color;
	}

	public static void drawString(String text, int x, int y, int color) {
		g.text(font(), text, x, y, opaque(color));
	}

	public static void drawCenteredString(String text, int x, int y, int color) {
		if (text.equals("§")) {
			// The font does not draw a section sign that has nothing to format.
			g.text(font(), FormattedCharSequence.codepoint('§', Style.EMPTY), x - 2, y, opaque(color));
			return;
		}

		g.text(font(), text, x - font().width(text) / 2, y, opaque(color));
	}

	public static void drawRect(int x0, int y0, int x1, int y1, int color) {
		g.fill(x0, y0, x1, y1, color);
	}

	public static void drawGradientRect(int x0, int y0, int x1, int y1, int top, int bottom) {
		g.fillGradient(x0, y0, x1, y1, top, bottom);
	}

	public static void drawSprite(String sprite, int x, int y, int width, int height) {
		g.blitSprite(GuiPipeline.TEXTURED, Identifier.withDefaultNamespace(sprite), x, y, width, height);
	}

	/** Part of a 256x256 interface texture. */
	public static void drawTexture(String texture, int x, int y, int u, int v, int width, int height) {
		g.blit(GuiPipeline.TEXTURED, Identifier.withDefaultNamespace("textures/gui/" + texture + ".png"), x, y, u, v, width, height, 256, 256);
	}

	/** Cuts text that is wider than its list entry. */
	public static String fit(String text, int width) {
		return font().plainSubstrByWidth(text, width);
	}

	/** Draws a part of a sprite, everything outside of the sprite is cut off. */
	public static void drawSpritePart(String sprite, int spriteWidth, int spriteHeight, int u, int v, int x, int y, int width, int height) {
		width = Math.min(width, spriteWidth - u);
		height = Math.min(height, spriteHeight - v);
		if (u >= 0 && v >= 0 && width > 0 && height > 0) {
			g.blitSprite(GuiPipeline.TEXTURED, Identifier.withDefaultNamespace(sprite), spriteWidth, spriteHeight, u, v, x, y, width, height);
		}
	}

	/**
	 * Draws an entity that stands at x, y. The offset and then the rotation are the ones 1.7.10 used
	 * after it turned the y axis up and let the z axis point to the player.
	 */
	public static void drawEntity(Entity entity, int x, int y, float scale, Vector3f offset, Quaternionf rotation) {
		EntityRenderState state = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity).createRenderState(entity, 1.0F);
		state.shadowPieces.clear();
		state.outlineColor = 0;
		state.lightCoords = FULL_BRIGHT;
		state.nameTag = null;
		state.leashStates = null;
		Quaternionf flip = new Quaternionf().rotateX((float)Math.PI);
		g.entity(state, scale, flip.transform(new Vector3f(offset)), flip.mul(rotation), null, x - 160, y - 160, x + 160, y + 160);
	}

	/** Draws a block that turns around its centre. */
	public static void drawBlock(BlockState block, int x, int y, float scale, float rotation) {
		Display.BlockDisplay display = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, Minecraft.getInstance().level);
		display.setBlockState(block);
		display.tick();
		Quaternionf turn = new Quaternionf().rotateX((float)Math.toRadians(25.0)).rotateY((float)Math.toRadians(-rotation));
		Vector3f offset = turn.transform(new Vector3f(-0.5F, 0.0F, -0.5F)).add(0.5F, 0.0F, 0.5F);
		drawEntity(display, x, y, scale, offset, turn);
	}
}
