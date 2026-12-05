package carbonconfiglib.gui.impl.carbon;

import java.util.List;
import java.util.Locale;

import carbonconfiglib.config.ConfigEntry;
import carbonconfiglib.config.ConfigSection;
import carbonconfiglib.gui.api.node.ConfigPath;
import carbonconfiglib.gui.api.node.IConfigFolderNode;
import carbonconfiglib.gui.api.node.IConfigNode;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Copyright 2023 Speiger, Meduris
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
public class ConfigNode implements IConfigFolderNode
{
	ConfigPath path;
	ConfigSection section;
	List<IConfigNode> children;
	
	public ConfigNode(ConfigSection section, ConfigPath path) {
		this.section = section;
		this.path = path;
	}

	@Override
	public List<IConfigNode> getChildren() {
		if(children == null) {
			children = new ObjectArrayList<>();
			for(ConfigSection sub : section.getChildren()) {
				children.add(new ConfigNode(sub, path.append(sub.getName())));
			}
			for(ConfigEntry<?> entry : section.getEntries()) {
				if(!entry.isNotHidden()) continue;
				children.add(new ConfigLeaf(entry, path.append(entry.getKey())));
			}
		}
		return children;
	}
	@Override
	public String getNodeName() { return section.getName().toLowerCase(Locale.ROOT); }
	@Override
	public Component getName() { return IConfigNode.createLabel(section.getName()); }
	@Override
	public Component getTooltip() {
		MutableComponent comp = Component.empty();
		comp.append(Component.literal(section.getName()).withStyle(ChatFormatting.YELLOW));
		String[] array = section.getComment();
		if(array != null && array.length > 0) {
			for(int i = 0;i<array.length;comp.append(Component.literal(array[i++]).withStyle(ChatFormatting.GRAY)).append("\n"));
		}
		return comp;
	}
}