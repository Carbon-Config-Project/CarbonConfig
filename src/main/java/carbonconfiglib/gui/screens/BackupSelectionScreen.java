package carbonconfiglib.gui.screens;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import com.mojang.blaze3d.vertex.PoseStack;

import carbonconfiglib.CarbonConfig;
import carbonconfiglib.gui.api.IModConfig;
import carbonconfiglib.gui.api.background.BackgroundTexture.BackgroundHolder;
import carbonconfiglib.gui.base.helpers.Align;
import carbonconfiglib.gui.base.helpers.GuiUtils;
import carbonconfiglib.gui.base.helpers.Icon;
import carbonconfiglib.gui.base.widgets.CarbonButton;
import carbonconfiglib.gui.base.widgets.CarbonList.ListEntry;
import carbonconfiglib.gui.base.widgets.CarbonList.ListState;
import carbonconfiglib.impl.internal.BackupManager;
import carbonconfiglib.impl.internal.BackupManager.BackupEntry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.SystemToast.SystemToastIds;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModInfo;

public class BackupSelectionScreen extends BaseScalingScreen
{
	private static final String[] DATA_TYPES = new String[]{"B", "KB", "MB", "GB", "TB", "PB"};
	private static final DecimalFormat FORMAT = new DecimalFormat("###,###.###", DecimalFormatSymbols.getInstance(Locale.ROOT));
	public static final DecimalFormat DATE_FORMAT = new DecimalFormat("#.##", DecimalFormatSymbols.getInstance(Locale.ROOT));
	ListState<BackupListEntry> listState = new ListState<>();
	BackgroundHolder holder;
	Component header;

	public BackupSelectionScreen(Screen parent, BackgroundHolder holder, IModConfig config, List<BackupEntry> entries) {
		super(parent);
		this.holder = holder;
		header = Component.literal(ModList.get().getModContainerById(config.getModId()).map(ModContainer::getModInfo).map(IModInfo::getDisplayName).orElse(config.getModId())).append(" -> ").append(config.getConfigName());
		for(BackupEntry target : entries) {
			listState.add(new BackupListEntry(config, target, this));
		}
		listState.sort(Comparator.comparing(BackupListEntry::getEntry, Comparator.reverseOrder()));
	}

	@Override
	protected void init() {
		if(closing) return;
		super.init();
		int minX = (int)(width * 0.15F);
		int maxX = (int)(width * 0.8F) - minX;
		int minY = (int)(height * 0.15F);
		int maxY = (int)(height * 0.8F) - minY;
		modlogo(2, 2, minY - 4, minY - 4);
		listArea(minX, minY, maxX, maxY, listState);
		button(-80, -35, 160, 20, Align.CENTER, Align.END, Component.translatable("gui.carbonconfig.back"), T -> onClose());
	}
	
 	@Override
	protected void setupScaleComponents() {
		int minY = (int)(height * 0.15F);
		button(minY, minY - 18, 16, 16, Component.literal("<"), buttonDelta(false));
		button(minY + 50, minY - 18, 16, 16, Component.literal(">"), buttonDelta(true));
	}
	
	@Override
	public void renderBackground(PoseStack matrix, int mouseX, int mouseY, float partialTicks) {
		super.renderBackground(matrix, mouseX, mouseY, partialTicks);
		if(!holder.shouldDisableInLevel() || minecraft.level == null) GuiUtils.renderBackground(0, width, 0, height, 0F, holder.getTexture());
		GuiUtils.renderListOverlay(0, width, (int)(height * 0.15F), (int)(height * 0.8F), width, height, holder.getTexture());
	}
	
	@Override
	public void renderForeground(PoseStack matrix, int mouseX, int mouseY, float partialTicks) {
		super.renderForeground(matrix, mouseX, mouseY, partialTicks);
		GuiUtils.renderListShadow(0, width, (int)(height * 0.15F), (int)(height * 0.8F), width, height);
		GuiUtils.drawScrollingShadowText(matrix, font, header, 0, 0, width, (int)(height * 0.15F)-20, Align.CENTER, -1, 0);
		GuiUtils.drawScrollingShadowText(matrix, font, Component.translatable("gui.carbonconfig.backup.header"), 0, 0, width, (int)(height * 0.15F)+20, Align.CENTER, -1, 0);
	}
	
	protected void drawScaleComponents(PoseStack stack, OptionInstance<Integer> scale) {
		int minY = (int)(height * 0.15F);
		int current = scale.get();
		drawUnalignedText(stack, Component.literal("Scale"), minY + 34, minY-(font.lineHeight*2), Align.CENTER, -1);
		drawUnalignedText(stack, current == 0 ? Component.translatable("options.guiScale.auto") : Component.literal(Integer.toString(current)), minY + 34, minY-font.lineHeight, Align.CENTER, -1);	
	}
	
	public static class BackupListEntry extends ListEntry<BackupListEntry> {
		BackupSelectionScreen owner;
		IModConfig config;
		BackupEntry entry;
		CarbonButton load = addChild(new CarbonButton(0, 0, 18, 18, Component.empty(), T -> load()).withIcon(Optional.of(Icon.EXPORT)).withTooltip(Component.translatable("gui.carbonconfig.pick")));
		CarbonButton delete = addChild(new CarbonButton(0, 0, 18, 18, Component.empty(), T -> delete()).withIcon(Optional.of(Icon.DELETE)).withTooltip(Component.translatable("gui.carbonconfig.delete")));
		
		public BackupListEntry(IModConfig config, BackupEntry entry, BackupSelectionScreen owner) {
			this.config = config;
			this.entry = entry;
			this.owner = owner;
		}
		
		public BackupEntry getEntry() {
			return entry;
		}
		
		@Override
		public int getItemHeight() {
			return 34;
		}
		
		private void delete() {
			BackupManager.deleteBackup(config, entry);
			owner.listState.remove(this);
			owner.listState.updateSearch();
		}
		
		private void load() {
			BackupManager.loadBackup(config, entry);
			if(CarbonConfig.BACKUP_TOASTS.get()) Minecraft.getInstance().getToasts().addToast(new SystemToast(SystemToastIds.TUTORIAL_HINT, Component.translatable("gui.carbonconfig.toast.load"), Component.translatable("gui.carbonconfig.toast.load.desc")));
			owner.onClose();
		}
		
		@Override
		protected boolean containsSearch(String searchString) {
			return false;
		}
		
		@Override
		public void render(PoseStack poseStack, int x, int top, int left, int width, int height, int mouseX, int mouseY, boolean selected, float partialTicks) {
			GuiUtils.drawTextureRegion(poseStack, left, Align.CENTER.alignStart(top, height, 22), 22, 22, Icon.TYPE_ICON.get(config.getConfigType()), 16, 16);
			font.draw(poseStack, Component.translatable("gui.carbonconfig.backup.entry", entry.getFileName()), left+25, top+2, -1);
			
			font.draw(poseStack, Component.translatable("gui.carbonconfig.backup.created", createDuration(Duration.between(entry.created(), LocalDateTime.now()))).withStyle(ChatFormatting.GRAY), left+25, top+font.lineHeight+2, -1);
			font.draw(poseStack, Component.translatable("gui.carbonconfig.backup.size", findBestMemory(entry.fileSize(), 1000), findBestMemory(entry.compressedSize(), 1000), ((int)(entry.getRatio()*100))+"%").withStyle(ChatFormatting.DARK_AQUA), left+25, top+font.lineHeight*2+2, -1);
			
			int right = left + width;
			load.x = right - 39;
			load.y = (int)Align.CENTER.alignStart(top, height, 18);
			load.render(poseStack, mouseX, mouseY, partialTicks);
			delete.x = right - 20;
			delete.y = (int)Align.CENTER.alignStart(top, height, 18);
			delete.render(poseStack, mouseX, mouseY, partialTicks);
		}
		
		private Component createDuration(Duration duration) {
			if(duration.toSeconds() < 100) return Component.translatable("gui.carbonconfig.ago.seconds", duration.toSeconds());
			if(duration.toMinutes() < 100) return Component.translatable("gui.carbonconfig.ago.minutes", duration.toMinutes());
			if(duration.toHours() < 100) return Component.translatable("gui.carbonconfig.ago.hours", duration.toHours());
			if(duration.toDays() < 40) return Component.translatable("gui.carbonconfig.ago.days", DATE_FORMAT.format(duration.toHours() / 24D));
			if(duration.toDays() < 365) return Component.translatable("gui.carbonconfig.ago.months", DATE_FORMAT.format(duration.toDays() / 30D));
			return Component.translatable("gui.carbonconfig.ago.years", DATE_FORMAT.format(duration.toDays() / 365D));
		}
		
		static String findBestMemory(long input, int threshold) {
			long actual = Math.abs(input);
			int layersFound = 0;
			for(int i = 0;i<DATA_TYPES.length;i++) {
				if(actual < threshold) {
					break;
				}
				actual >>= 10;
				layersFound++;
			}
			FORMAT.setMaximumFractionDigits(Math.max(0, actual >= 100 ? 0 : (actual >= 10 ? 1 : 2)));
			return FORMAT.format(input * (1D / (1L << (10*layersFound))))+DATA_TYPES[Math.min(DATA_TYPES.length-1, layersFound)];
		}
	}
}
