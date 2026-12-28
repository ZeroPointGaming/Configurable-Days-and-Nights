package com.configurabledaysnights.mixin.client;

import com.configurabledaysnights.client.LengthButton;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps the "Day and Night Length..." button on World Options (Minecraft 26.2) or Options (older versions).
 *
 * This runs just before each frame instead of in the screen's init, so it comes after every
 * other mod has added its buttons. If one takes our spot or clears the screen, we move or come back.
 */
@Mixin(Screen.class)
public abstract class ScreenMixin {
	//? if fabric {
	@Shadow @Final private List<Renderable> renderables;
	//?} else {
	/*@Shadow @Final public List<Renderable> renderables;
	*///?}

	@Shadow @Final private List<GuiEventListener> children;
	@Shadow @Final private List<NarratableEntry> narratables;

	@Unique private Button configurabledaysnights$button;

	//? if >=26.1 {
	@Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"))
	//?} else {
	/*@Inject(method = "renderWithTooltip", at = @At("HEAD"))
	*///?}
	private void configurabledaysnights$keepButton(CallbackInfo ci) {
		Screen self = (Screen) (Object) this;
		if (!LengthButton.belongsOn(self) || !LengthButton.isWorldOwner(Minecraft.getInstance())) {
			return;
		}
		if (this.configurabledaysnights$button == null) {
			this.configurabledaysnights$button = LengthButton.create(self);
		}
		Button button = this.configurabledaysnights$button;
		configurabledaysnights$addIfMissing(this.children, button);
		configurabledaysnights$addIfMissing(this.renderables, button);
		configurabledaysnights$addIfMissing(this.narratables, button);
		button.visible = true;
		button.active = true;
		LengthButton.place(button, self);
	}

	@Unique
	private static <T> void configurabledaysnights$addIfMissing(List<T> list, T widget) {
		if (!list.contains(widget)) {
			list.add(widget);
		}
	}
}
