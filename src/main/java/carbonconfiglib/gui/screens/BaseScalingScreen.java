package carbonconfiglib.gui.screens;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.Window;

import carbonconfiglib.CarbonConfig;
import carbonconfiglib.gui.base.helpers.FeatureChecker;
import carbonconfiglib.gui.base.helpers.IScaleTransferScreen;
import carbonconfiglib.gui.base.screen.BaseCarbonScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;

public abstract class BaseScalingScreen extends BaseCarbonScreen implements IScaleTransferScreen {
	FeatureChecker scaleIndicators = new FeatureChecker(CarbonConfig.SCALE_INDICATORS);
	private Screen parent;
	private int startScale = Minecraft.getInstance().options.guiScale().get();
	protected boolean closing = false;
	private Runnable scaleCallback;
	
	public BaseScalingScreen(Screen parent) {
		this.parent = parent;
	}
	
	protected void setScaleCallback(Runnable run) {
		this.scaleCallback = run;
	}
	
	@Override
	protected void init() {
		if(closing) return;
		super.init();
		if(scaleIndicators.get()) setupScaleComponents();
	}
	
	protected OnPress buttonDelta(boolean forward) {
		return T -> onScaleChange(forward ? 1 : -1);
	}
	
	private void onScaleChange(int delta) {
		Window window = minecraft.getWindow();
        double x = minecraft.mouseHandler.xpos() * (double) window.getGuiScaledWidth() / (double) window.getScreenWidth();
        double y = minecraft.mouseHandler.ypos() * (double) window.getGuiScaledHeight() / (double) window.getScreenHeight();
		int index = children().indexOf(getChildAt(x, y).orElse(null));
		OptionInstance<Integer> type = minecraft.options.guiScale();
		int max = minecraft.getWindow().calculateScale(0, minecraft.isEnforceUnicode());
		int value = type.get();
		if(delta < 0 && value == 0) value = max;
		else if(delta > 0 && value == max) value = 0;
		else value += delta;
		type.set(value);
		minecraft.resizeDisplay();
		if(scaleCallback != null) scaleCallback.run();
		applyMousePosition(index);
	}
	
	private void applyMousePosition(int index) {
		if(index < 0 || index >= children().size()) return;
		ScreenRectangle rect = children().get(index).getRectangle();
		float x = rect.left() + (rect.width() >> 1);
		float y = rect.top() + (rect.height() >> 1);
		Window window = minecraft.getWindow();
		x = x / window.getGuiScaledWidth() * window.getScreenWidth();
		y = y / window.getGuiScaledHeight() * window.getScreenHeight();
        GLFW.glfwSetCursorPos(window.getWindow(), x, y);
	}
	
	@Override
	public void transferBaseScale(int scale) {
		startScale = scale;
	}
	
	@Override
	public void drawBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
		if(scaleIndicators.hasUpdated()) init();
	}
	
	@Override
	public void drawForeground(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
		if(scaleIndicators.get()) {
			drawScaleComponents(graphics, Minecraft.getInstance().options.guiScale());
		}
	}
	
	@Override
	public void onClose() {
		if(parent == null) {
			ensureBack();
			super.onClose();
			return;
		}
		openParent();
	}
	
	protected Screen getParentScreen() {
		return parent;
	}
	
	protected static void openExternalScreen(Screen screen) {
		if(Minecraft.getInstance().screen instanceof BaseScalingScreen scaling) scaling.setScreen(screen);
		else BaseCarbonScreen.setExternalScreen(screen);
	}
	
	@Override
	protected void setScreen(Screen screen) {
		if(screen instanceof IScaleTransferScreen scale) scale.transferBaseScale(startScale);
		else ensureBack();
		super.setScreen(screen);
	}
	
	protected void openParent() {
		if(parent instanceof IScaleTransferScreen scale) scale.transferBaseScale(startScale);
		else ensureBack();
		setScreen(parent);
	}
	
	private void ensureBack() {
		if(!scaleIndicators.get()) return;
		OptionInstance<Integer> type = minecraft.options.guiScale();
		if(startScale != type.get()) {
			closing = true;
			type.set(startScale);
			minecraft.resizeDisplay();
			closing = false;
		}
	}
	
	protected abstract void setupScaleComponents();
	protected abstract void drawScaleComponents(GuiGraphics graphics, OptionInstance<Integer> scale);
}
