package ninjabrainbot.model;

import ninjabrainbot.event.ObservableProperty;
import ninjabrainbot.io.preferences.NinjabrainBotPreferences;
import ninjabrainbot.io.preferences.UnsavedPreferences;
import ninjabrainbot.model.actions.ActionExecutor;
import ninjabrainbot.model.datastate.DataState;
import ninjabrainbot.model.datastate.IDataState;
import ninjabrainbot.model.datastate.common.IDetailedPlayerPosition;
import ninjabrainbot.model.datastate.common.ResultType;
import ninjabrainbot.model.datastate.endereye.EnderEyeThrowFactory;
import ninjabrainbot.model.datastate.endereye.F3IData;
import ninjabrainbot.model.datastate.endereye.IEnderEyeThrowFactory;
import ninjabrainbot.model.domainmodel.DomainModel;
import ninjabrainbot.model.environmentstate.EnvironmentState;
import ninjabrainbot.model.input.PlayerPositionInputHandler;
import ninjabrainbot.util.FakeCoordinateInputSource;
import ninjabrainbot.util.TestUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ResultTypeProviderTests {

	NinjabrainBotPreferences preferences;
	DomainModel domainModel;
	ActionExecutor actionExecutor;
	IDataState dataState;

	@BeforeEach
	void setup() {
		preferences = new NinjabrainBotPreferences(new UnsavedPreferences());
		domainModel = new DomainModel();
		actionExecutor = new ActionExecutor(domainModel);
		dataState = new DataState(domainModel, new EnvironmentState(domainModel, preferences));
		domainModel.finishInitialization();
	}

	@Test
	void resultTypeUpdatesCorrectly() {
		FakeCoordinateInputSource coordinateInputSource = new FakeCoordinateInputSource();
		IEnderEyeThrowFactory enderEyeThrowFactory = new EnderEyeThrowFactory(preferences, dataState.boatDataState());
		new PlayerPositionInputHandler(coordinateInputSource, dataState, actionExecutor, preferences, enderEyeThrowFactory);

		ObservableProperty<IDetailedPlayerPosition> playerPositionStream = coordinateInputSource.whenNewDetailedPlayerPositionInputted;
		ObservableProperty<F3IData> f3iStream = coordinateInputSource.whenNewF3IInputted;

		assertEquals(dataState.resultType().get(), ResultType.NONE);

		f3iStream.notifySubscribers(new F3IData(1, 0, 0));

		playerPositionStream.notifySubscribers(TestUtils.createPlayerPositionInNether(213, 142, -45));

		playerPositionStream.notifySubscribers(TestUtils.createPlayerPosition(2000, 1000, -45));
		assertEquals(dataState.resultType().get(), ResultType.TRIANGULATION);
		assertTrue(dataState.calculatorResult().get().success());
		double distanceAfterFirstThrow = dataState.calculatorResult().get().getBestPrediction().getOverworldDistance();

		playerPositionStream.notifySubscribers(TestUtils.createPlayerPosition(2000, 1000, 45));
		assertEquals(dataState.resultType().get(), ResultType.FAILED);
		assertFalse(dataState.calculatorResult().get().success());

		domainModel.undoUnderWriteLock();
		assertEquals(dataState.resultType().get(), ResultType.TRIANGULATION);
		assertTrue(dataState.calculatorResult().get().success());
		assertEquals(dataState.calculatorResult().get().getBestPrediction().getOverworldDistance(), distanceAfterFirstThrow);

		domainModel.undoUnderWriteLock();

		domainModel.undoUnderWriteLock();

		domainModel.undoUnderWriteLock();
		assertEquals(dataState.resultType().get(), ResultType.NONE);
	}

}
