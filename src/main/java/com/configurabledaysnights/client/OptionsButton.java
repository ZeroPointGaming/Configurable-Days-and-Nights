package com.configurabledaysnights.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * The "Day and Night Length..." button on Pause menu > Options.
 *
 * It is checked just before each frame, after every other mod has added its buttons.
 * If one takes our spot or removes our button, we move or come back.
 */
final class OptionsButton extends Button {
	private static final Component LABEL = Component.literal("Day and Night Length...");
	/** Centered and as wide as Done, so mods that line their buttons up with a column don't mistake ours for one. */
	private static final int ROW_WIDTH = 200;
	private static final int CORNER_WIDTH = 98;
	private static final int BUTTON_HEIGHT = 20;
	private static final int GAP = 4;
	/** Height of the title line at the top and of the bar with Done at the bottom. */
	private static final int BAR_HEIGHT = 33;

	private OptionsButton(Minecraft minecraft, Screen parent) {
		super(0, 0, ROW_WIDTH, BUTTON_HEIGHT, LABEL, button -> minecraft.setScreen(new DayNightSettingsScreen(parent)), DEFAULT_NARRATION);
	}

	static void onRender(ScreenEvent.Render.Pre event) {
		Screen screen = event.getScreen();
		if (!(screen instanceof OptionsScreen) || !isWorldOwner(screen.getMinecraft())) {
			return;
		}
		OptionsButton button = null;
		for (GuiEventListener child : screen.children) {
			if (child instanceof OptionsButton ours) {
				button = ours;
			}
		}
		if (button == null) {
			screen.renderables.removeIf(OptionsButton.class::isInstance);
			screen.narratables.removeIf(OptionsButton.class::isInstance);
			button = new OptionsButton(screen.getMinecraft(), screen);
			screen.children.add(button);
		}
		if (!screen.renderables.contains(button)) {
			screen.renderables.add(button);
		}
		if (!screen.narratables.contains(button)) {
			screen.narratables.add(button);
		}
		button.visible = true;
		button.active = true;
		button.place(screen);
	}

	/** On someone else's server the local config file does nothing, so only the world's owner gets the button. */
	private static boolean isWorldOwner(Minecraft minecraft) {
		IntegratedServer server = minecraft.getSingleplayerServer();
		return server != null && minecraft.player != null && server.isSingleplayerOwner(minecraft.player.getGameProfile());
	}

	/** Puts the button in its own row under everything else, or in the nearest free spot if that row doesn't fit. */
	private void place(Screen screen) {
		int footerTop = screen.height - BAR_HEIGHT;
		int contentBottom = BAR_HEIGHT;
		List<ScreenRectangle> taken = new ArrayList<>();
		for (GuiEventListener listener : screen.children()) {
			if (listener == this || listener instanceof AbstractWidget widget && !widget.visible) {
				continue;
			}
			ScreenRectangle area = listener.getRectangle();
			if (area.width() <= 0 || area.height() <= 0) {
				continue;
			}
			taken.add(area);
			if (area.top() < footerTop) {
				contentBottom = Math.max(contentBottom, area.bottom());
			}
		}

		ScreenRectangle spot = findSpot(taken, contentBottom + GAP, footerTop, screen.width);
		this.setRectangle(spot.width(), spot.height(), spot.left(), spot.top());
	}

	private static ScreenRectangle findSpot(List<ScreenRectangle> taken, int firstRow, int footerTop, int width) {
		int left = (width - ROW_WIDTH) / 2;
		int lastRow = footerTop - BUTTON_HEIGHT;
		// Starts under the other buttons, then works up. In a small window that finds the gap under the top row.
		for (int y = Math.min(firstRow, lastRow); y >= BAR_HEIGHT; y--) {
			if (isFree(new ScreenRectangle(left, y - GAP + 1, ROW_WIDTH, BUTTON_HEIGHT + 2 * (GAP - 1)), taken)) {
				return new ScreenRectangle(left, y, ROW_WIDTH, BUTTON_HEIGHT);
			}
		}
		// The middle is full: use a corner beside the title or beside Done.
		int right = width - CORNER_WIDTH - GAP;
		int barOffset = (BAR_HEIGHT - BUTTON_HEIGHT) / 2;
		ScreenRectangle topLeft = new ScreenRectangle(GAP, barOffset, CORNER_WIDTH, BUTTON_HEIGHT);
		for (ScreenRectangle corner : List.of(
			topLeft,
			new ScreenRectangle(right, barOffset, CORNER_WIDTH, BUTTON_HEIGHT),
			new ScreenRectangle(GAP, footerTop + barOffset, CORNER_WIDTH, BUTTON_HEIGHT),
			new ScreenRectangle(right, footerTop + barOffset, CORNER_WIDTH, BUTTON_HEIGHT)
		)) {
			if (isFree(corner, taken)) {
				return corner;
			}
		}
		return topLeft;
	}

	private static boolean isFree(ScreenRectangle spot, List<ScreenRectangle> taken) {
		return taken.stream().noneMatch(other -> spot.left() < other.right() && spot.right() > other.left()
			&& spot.top() < other.bottom() && spot.bottom() > other.top());
	}
}
