package ninjabrainbot.model.input;

import ninjabrainbot.event.DisposeHandler;
import ninjabrainbot.event.IDisposable;
import ninjabrainbot.io.mcinstance.IActiveInstanceProvider;
import ninjabrainbot.io.mcinstance.IMinecraftWorldFile;
import ninjabrainbot.io.preferences.NinjabrainBotPreferences;
import ninjabrainbot.model.actions.IActionExecutor;
import ninjabrainbot.model.actions.common.ResetAction;
import ninjabrainbot.model.datastate.IDataState;
import ninjabrainbot.model.domainmodel.IDomainModel;

/**
 * Listens to active instance changes and decides if/how the changes should affect the data state.
 */
public class ActiveInstanceInputHandler implements IDisposable {

	private final IActiveInstanceProvider activeInstanceProvider;
	private final NinjabrainBotPreferences preferences;
	private final IDomainModel domainModel;
	private final IDataState dataState;
	private final IActionExecutor actionExecutor;

	private final DisposeHandler disposeHandler = new DisposeHandler();

	private IMinecraftWorldFile lastActiveMinecraftWorldFile;

	public ActiveInstanceInputHandler(IActiveInstanceProvider activeInstanceProvider, IDomainModel domainModel, IDataState dataState, IActionExecutor actionExecutor, NinjabrainBotPreferences preferences) {
		this.activeInstanceProvider = activeInstanceProvider;
		this.preferences = preferences;
		this.domainModel = domainModel;
		this.dataState = dataState;
		this.actionExecutor = actionExecutor;
		lastActiveMinecraftWorldFile = activeInstanceProvider.activeMinecraftWorld().get();

		disposeHandler.add(activeInstanceProvider.activeMinecraftWorld().subscribe(this::onActiveMinecraftWorldChanged));
	}

	private void onActiveMinecraftWorldChanged(IMinecraftWorldFile newWorldFile) {
		if (shouldReset(newWorldFile))
			actionExecutor.executeImmediately(new ResetAction(domainModel));
		lastActiveMinecraftWorldFile = newWorldFile;
	}

	private boolean shouldReset(IMinecraftWorldFile newWorldFile) {
		if (dataState.locked().get())
			return false;

		if (domainModel.isReset())
			return false;

		if (!preferences.autoResetWhenChangingInstance.get())
			return false;

		if (lastActiveMinecraftWorldFile == null)
			return false;

		return true;
	}

	@Override
	public void dispose() {
		disposeHandler.dispose();
	}

}
