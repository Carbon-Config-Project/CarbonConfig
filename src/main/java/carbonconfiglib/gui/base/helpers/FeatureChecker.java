package carbonconfiglib.gui.base.helpers;

import carbonconfiglib.config.ConfigEntry.BoolValue;

public class FeatureChecker {
	BoolValue actual;
	boolean lastState;
	
	public FeatureChecker(BoolValue actual) {
		this.actual = actual;
		this.lastState = actual.get();
	}
	
	public boolean hasUpdated() {
		boolean newState = actual.get();
		if(newState != lastState) {
			lastState = newState;
			return true;
		}
		return false;
	}
	
	public boolean get() {
		return lastState;
	}
}
