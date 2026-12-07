package com.configurabledaysnights.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;

/** The "Day and Night Length..." button on World Options, and where it goes. */
public final class WorldOptionsButton {
	private static final Component LABEL = Component.literal("Day and Night Length...");
	/**
	 * Centered and as wide as Done, so it doesn't line up with either column. Soft Foliage puts its own
	 * button next to the lowest left-column button at least 100 wide, and must not mistake ours for one.
	 */
	private static final int ROW_WIDTH = 200;
	private static final int CORNER_WIDTH = 98;
	private static final int BUTTON_HEIGHT = 20;
	private static final int GAP = 4;
	/** Height of the vanilla header (title) and footer (Done). */
	private static final int BAR_HEIGHT = 33;

	private WorldOptionsButton() {
	}

	/** On someone else's server the local config file does nothing, so only the world's owner gets the button. */
	public static boolean isWorldOwner(Minecraft minecraft) {
		IntegratedServer server = minecraft.getSingleplayerServer();
		return server != null && minecraft.player != null && server.isSingleplayerOwner(minecraft.player.nameAndId());
	}

	public static Button create(Minecraft minecraft, Screen parent) {
		return Button.builder(LABEL, button -> minecraft.gui.setScreen(new DayNightSettingsScreen(parent))).build();
	}

	/** Puts the button in its own row under everything else, or in the nearest free spot if that row doesn't fit. */
	public static void place(Button button, List<? extends GuiEventListener> widgets, int width, int height) {
		int footerTop = height - BAR_HEIGHT;
		int contentBottom = BAR_HEIGHT;
		List<ScreenRectangle> taken = new ArrayList<>();
		for (GuiEventListener listener : widgets) {
			if (listener == button || listener instanceof AbstractWidget widget && !widget.visible) {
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

		ScreenRectangle spot = findSpot(taken, contentBottom + GAP, footerTop, width);
		button.setRectangle(spot.width(), spot.height(), spot.left(), spot.top());
	}

	private static ScreenRectangle findSpot(List<ScreenRectangle> taken, int firstRow, int footerTop, int width) {
		int left = (width - ROW_WIDTH) / 2;
		int lastRow = footerTop - BUTTON_HEIGHT;
		// Starts under the other buttons, then works up in case there is a gap between them.
		for (int y = Math.min(firstRow, lastRow); y >= BAR_HEIGHT; y--) {
			ScreenRectangle row = new ScreenRectangle(left, y, ROW_WIDTH, BUTTON_HEIGHT);
			if (isFree(row, taken)) {
				return row;
			}
		}
		// The middle is full: use a corner beside the title or beside Done.
		int right = width - CORNER_WIDTH - GAP;
		int top = (BAR_HEIGHT - BUTTON_HEIGHT) / 2;
		ScreenRectangle topLeft = new ScreenRectangle(GAP, top, CORNER_WIDTH, BUTTON_HEIGHT);
		for (ScreenRectangle corner : List.of(
			topLeft,
			new ScreenRectangle(right, top, CORNER_WIDTH, BUTTON_HEIGHT),
			new ScreenRectangle(GAP, footerTop + top, CORNER_WIDTH, BUTTON_HEIGHT),
			new ScreenRectangle(right, footerTop + top, CORNER_WIDTH, BUTTON_HEIGHT)
		)) {
			if (isFree(corner, taken)) {
				return corner;
			}
		}
		return topLeft;
	}

	private static boolean isFree(ScreenRectangle spot, List<ScreenRectangle> taken) {
		return taken.stream().noneMatch(spot::overlaps);
	}
}
