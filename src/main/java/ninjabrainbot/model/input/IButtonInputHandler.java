package ninjabrainbot.model.input;

import ninjabrainbot.model.datastate.endereye.IEnderEyeThrow;

public interface IButtonInputHandler {

	void onResetButtonPressed();

	void onUndoButtonPressed();

	void onRedoButtonPressed();

	void onRemoveThrowButtonPressed(IEnderEyeThrow throwToRemove);

}
