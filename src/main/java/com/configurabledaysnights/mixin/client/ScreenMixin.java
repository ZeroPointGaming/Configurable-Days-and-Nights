package com.configurabledaysnights.mixin.client;

import com.configurabledaysnights.client.WorldOptionsButton;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.WorldOptionsScreen;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps the "Day and Night Length..." button on Options > World Options (Minecraft 26.2).
 *
 * This runs just before each frame instead of in WorldOptionsScreen.init, so it comes after every
 * other mod has added its buttons. If one takes our spot or clears the screen, we move or come back.
 */
@Mixin(Screen.class)
public abstract class ScreenMixin {
	@Shadow @Final protected Minecraft minecraft;
	@Shadow public int width;
	@Shadow public int height;
	@Shadow @Final private List<GuiEventListener> children;
	@Shadow @Final private List<Renderable> renderables;

	@Unique private @Nullable Button configurabledaysnights$button;

	@Shadow protected abstract <T extends GuiEventListener & Renderable & NarratableEntry> T addRenderableWidget(T widget);

	@Shadow protected abstract void removeWidget(GuiEventListener widget);

	@Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"))
	private void configurabledaysnights$keepButton(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
		Screen self = (Screen) (Object) this;
		if (!(self instanceof WorldOptionsScreen) || !WorldOptionsButton.isWorldOwner(this.minecraft)) {
			return;
		}
		if (this.configurabledaysnights$button == null) {
			this.configurabledaysnights$button = WorldOptionsButton.create(this.minecraft, self);
		}
		Button button = this.configurabledaysnights$button;
		if (!this.children.contains(button) || !this.renderables.contains(button)) {
			this.removeWidget(button); // In case only one of the two lists lost it.
			this.addRenderableWidget(button);
		}
		button.visible = true;
		button.active = true;
		WorldOptionsButton.place(button, this.children, this.width, this.height);
	}
}
