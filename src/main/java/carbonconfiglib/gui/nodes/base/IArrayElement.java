package carbonconfiglib.gui.nodes.base;

import carbonconfiglib.gui.api.node.INode;

public interface IArrayElement {
	int indexOf(INode node);
	void removeNode(int index);
}
