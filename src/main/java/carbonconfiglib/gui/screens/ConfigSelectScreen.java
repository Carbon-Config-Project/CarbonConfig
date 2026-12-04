package carbonconfiglib.gui.screens;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import com.mojang.blaze3d.platform.NativeImage;

import carbonconfiglib.gui.api.IModConfig;
import carbonconfiglib.gui.api.IModConfig.IConfigTarget;
import carbonconfiglib.gui.api.IModConfig.WorldConfigTarget;
import carbonconfiglib.gui.api.background.BackgroundTexture.BackgroundHolder;
import carbonconfiglib.gui.base.helpers.Align;
import carbonconfiglib.gui.base.helpers.GuiUtils;
import carbonconfiglib.gui.base.widgets.CarbonButton;
import carbonconfiglib.gui.base.widgets.CarbonEditBox.TextState;
import carbonconfiglib.gui.base.widgets.CarbonList.ListEntry;
import carbonconfiglib.gui.base.widgets.CarbonList.ListState;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelSummary;

/**
 * Copyright 2026 Speiger, Meduris
 * 
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * 
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
public class ConfigSelectScreen extends BaseScalingScreen
{
	ListState<WorldElement> listState = new ListState<>();
	TextState searchState = new TextState().setSuggestion(I18n.get("gui.carbonconfig.search")).setCallback(listState::search);
	BackgroundHolder holder;
	Component header;
	
	public ConfigSelectScreen(Screen parent, BackgroundHolder holder, IModConfig config) {
		super(parent);
		this.holder = holder;
		header = Component.translatable("gui.carbonconfig.select_world");
		for(IConfigTarget target : config.getPotentialFiles()) {
			listState.add(new WorldElement(config, target, holder, parent));
		}
	}

	@Override
	protected void init() {
		super.init();
		listState.forEach(WorldElement::init);
		int searchWidth = (int)(width * 0.3F);
		int minX = (int)(width * 0.15F);
		int maxX = (int)(width * 0.8F) - minX;
		int minY = (int)(height * 0.15F);
		int maxY = (int)(height * 0.8F) - minY;
		modlogo(2, 2, minY - 4, minY - 4);
		listArea(minX, minY, maxX, maxY, listState);
		text(-(searchWidth >> 1), minY - 20, searchWidth, 16, Align.CENTER, Align.START, searchState);
		button(-80, -35, 160, 20, Align.CENTER, Align.END, Component.translatable("gui.carbonconfig.back"), _ -> onClose());
	}
	
	protected void setupScaleComponents() {
		int minY = (int)(height * 0.15F);
		button(minY, minY - 18, 16, 16, Component.literal("<"), buttonDelta(false));
		button(minY + 50, minY - 18, 16, 16, Component.literal(">"), buttonDelta(true));
	}
	
	@Override
	public void drawBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
		super.drawBackground(graphics, mouseX, mouseY, partialTicks);
		if(!holder.shouldDisableInLevel() || minecraft.level == null) GuiUtils.renderBackground(graphics, 0, width, 0, height, 0F, holder.getTexture());
		GuiUtils.renderListOverlay(graphics, 0, width, (int)(height * 0.15F), (int)(height * 0.8F), width, height, holder.getTexture());
	}
	
	@Override
	public void drawForeground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
		super.drawForeground(graphics, mouseX, mouseY, partialTicks);
		GuiUtils.renderListShadow(graphics, 0, width, (int)(height * 0.15F), (int)(height * 0.8F), width, height);
		GuiUtils.drawScrollingShadowText(graphics, font, header, 0, 0, width, (int)(height * 0.15F)-20, Align.CENTER, -1, 0);
	}
	
	@Override
	protected void drawScaleComponents(GuiGraphicsExtractor graphics, OptionInstance<Integer> scale) {
		int minY = (int)(height * 0.15F);
		int current = scale.get();
		drawUnalignedText(graphics, Component.literal("Scale"), minY + 34, minY-(font.lineHeight*2), Align.CENTER, -1);
		drawUnalignedText(graphics, scale.toString.apply(current), minY + 34, minY-font.lineHeight, Align.CENTER, -1);
	}
	
	@Override
	public void removed() {
		listState.getNodes().forEach(WorldElement::cleanup);
		super.removed();
	}
	
	public static class WorldElement extends ListEntry<WorldElement> {
		IModConfig config;
		IConfigTarget target;
		Screen parent;
		BackgroundHolder holder;
		DynamicTexture texture;
		Component title;
		Component path;
		CarbonButton button;
		
		public WorldElement(IModConfig config, IConfigTarget target, BackgroundHolder holder, Screen parent) {
			this.config = config;
			this.target = target;
			this.holder = holder;
			this.parent = parent;
			if(target instanceof WorldConfigTarget) {
				LevelSummary sum = ((WorldConfigTarget)target).getSummary();
				loadIcon(sum.getIcon());
				title = Component.literal(sum.getLevelName());
				path = Component.literal(sum.getLevelId()).withStyle(ChatFormatting.GRAY);
			}
			else {
				title = Component.literal(target.getName());
				Path folder = target.getFolder();
				int index = folder.getNameCount();
				path = Component.literal(folder.subpath(index-3, index).toString()).withStyle(ChatFormatting.GRAY);
			}
			button = addChild(new CarbonButton(0, 0, 52, 20, Component.translatable(Files.exists(target.getConfigFile()) ? "gui.carbonconfig.pick" : "gui.carbonconfig.create"), _ -> onPick()));
		}
		
		public void init() {
			if(texture != null) return;
			if(target instanceof WorldConfigTarget) {
				loadIcon(((WorldConfigTarget)target).getSummary().getIcon());
			}
		}
		
		@Override
		protected boolean containsSearch(String searchString) {
			return false;
		}

		@Override
		public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean selected, float partialTicks) {
			button.setX(getContentRight()-62);
			button.setY(getContentY() + 2);
			button.extractRenderState(graphics, mouseX, mouseY, partialTicks);
			GuiUtils.drawScrollingText(graphics, font, title, getContentX()+29, getContentY()+2, 150, 10, Align.START, -1, 0);
			GuiUtils.drawScrollingText(graphics, font, path, getContentX()+29, getContentY()+12, 150, 10, Align.START, -1, 0);
			if(texture != null) {
				graphics.blit(texture.getTextureView(), texture.getSampler(), 0, 0, 24, 24, 0F, 1F, 0F, 1F);
			}
		}
		
		private void onPick() {
			Path file = target.getConfigFile();
			if(Files.notExists(file)) {
				if(!config.createConfig(file)) {
					return;
				}
			}
			IModConfig config = this.config.loadFromFile(file);
			if(config == null) {
				Minecraft.getInstance().gui.setScreen(parent);
				return;
			}
			openExternalScreen(new ConfigScreen(config, holder, parent));
		}
		
		private void loadIcon(Path iconFile) {
			try(InputStream stream = Files.newInputStream(iconFile)) {
				NativeImage image = NativeImage.read(stream);
				if(image == null || image.getWidth() != 64 || image.getHeight() != 64) return;
				texture = new DynamicTexture(() -> "Carbon Skin", image);
				texture.upload();
			}
			catch(Exception e) { e.printStackTrace(); }
		}
		
		private void cleanup() {
			if(texture == null) return;
			texture.close();
			texture = null;
		}
	}
}
