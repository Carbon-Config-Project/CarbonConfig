package carbonconfiglib.gui.nodes.base;

import java.util.List;

import carbonconfiglib.api.ISuggestionProvider.Suggestion;
import carbonconfiglib.gui.api.node.IArrayNode;
import carbonconfiglib.gui.api.node.INode;
import carbonconfiglib.gui.api.node.IValueNode;
import carbonconfiglib.gui.base.helpers.Align;
import carbonconfiglib.gui.base.helpers.GuiUtils;
import carbonconfiglib.impl.ReloadMode;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import speiger.src.collections.objects.utils.ObjectLists;

public class WrappedArrayElement extends BaseElement {
	INode node;
	List<BaseElement> children;
	int lastLayer = -1;
	
	public WrappedArrayElement(INode node, List<BaseElement> children) {
		this.node = node;
		this.children = children;
		children.forEach(this::addChild);
	}
	
	@Override
	protected void createTemp() {
		children.forEach(BaseElement::createTemp);
	}

	@Override
	protected void deleteTempIfNeeded() {
		children.forEach(BaseElement::deleteTempIfNeeded);
	}
	
	@Override
	protected boolean hasTemps() {
		for(BaseElement child : children) {
			if(child.hasTemps()) return true;
		}
		return false;
	}
	
	@Override
	protected boolean isOverChild(int mouseX, int mouseY) {
		for(BaseElement el : children) {
			if(el.isOverChild(mouseX, mouseY)) return true;
		}
		return false;
	}

	@Override
	protected void setEditable(boolean value) {
		children.forEach(T -> T.setEditable(value));
	}

	@Override
	protected void setRightComponentsVisible(boolean value) {
		children.forEach(T -> T.setRightComponentsVisible(value));
	}

	@Override
	protected boolean isValue() { return true; }
	@Override
	protected ReloadMode getReloadState() {
		ReloadMode mode = null;
		for(BaseElement entry : children) {
			mode = ReloadMode.or(mode, entry.getReloadState());
		}
		return mode; 
	}
	
	@Override
	public String getNodeName() { return node.getNodeName(); }

	@Override
	public Component getName() { return node.getName(); }

	@Override
	public Component getTooltip() { return node.getTooltip(); }
	
	@Override
	public int calculateWidth(Font font) {
		int count = 0;
		for(BaseElement child : children) {
			count = Math.max(count, child.calculateWidth(font));
		}
		return count;
	}
	
	@Override
	public int getItemHeight() {
		int count = 0;
		for(BaseElement child : children) {
			count += child.getItemHeight();
		}
		return count + (children.size()*2);
	}
	
	@Override
	protected void onFocusedChanged() {
		if(!requiresFocus()) return;
		for(BaseElement child : children) {
			child.setFocused(isFocused());
		}
	}
	
	@Override
	public void renderLeftPart(GuiGraphics graphics, int left, int top, int width, int height, int mouseX, int mouseY, boolean selected, float partialTicks) {
		GuiUtils.drawScrollingShadowText(graphics, font, shouldRenderIndex() ? Component.literal(index(node)+": ") : node.getName(), left, top, width, height, Align.START, -1, sinceFullyVisible);
	}

	@Override
	public void renderRightPart(GuiGraphics graphics, int left, int top, int desiredWidth, int width, int height, int mouseX, int mouseY, boolean selected, float partialTicks) {
		if(layer != lastLayer) {
			children.forEach(owner::bindToSelf);
			lastLayer = layer;
		}
		for(BaseElement child : children) {
			if(child.context == null) {
				child.setContext(context);
			}
			int compHeight = child.getItemHeight();
			child.setRightComponentsVisible(true);
			child.renderRightSide(graphics, left, top, desiredWidth, compHeight, mouseX, mouseY, selected, partialTicks, false, 1F, 0);
			top += compHeight;
		}
		
	}

	@Override
	protected List<Suggestion> getSuggestions() {
		if(node instanceof IArrayNode) return ((IArrayNode)node).getSuggestions();
		if(node instanceof IValueNode && !((IValueNode)node).isForcingSuggestions()) return ((IValueNode)node).getSuggestions();
		return ObjectLists.empty();
	}

	@Override
	protected boolean isChanged() {
		for(BaseElement child : children) {
			if(child.isChanged()) return true;
		}
		return false;
	}

	@Override
	protected boolean isNotDefault() {
		for(BaseElement child : children) {
			if(child.isNotDefault()) return true;
		}
		return false;
	}

	@Override
	protected void onRevert() {
		children.forEach(BaseElement::onRevert);
	}

	@Override
	protected void onReset() {
		children.forEach(BaseElement::onReset);
	}

	@Override
	protected void onArrayDelete() {
		children.forEach(BaseElement::onArrayDelete);
	}
	
}