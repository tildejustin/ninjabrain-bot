package ninjabrainbot.model.datastate.calculator;

import ninjabrainbot.event.DisposeHandler;
import ninjabrainbot.event.IDisposable;
import ninjabrainbot.event.IObservable;
import ninjabrainbot.event.IObservableList;
import ninjabrainbot.model.datastate.common.IPlayerPosition;
import ninjabrainbot.model.datastate.endereye.IEnderEyeThrow;
import ninjabrainbot.model.datastate.stronghold.ChunkPrediction;
import ninjabrainbot.model.datastate.stronghold.TopPredictionProvider;
import ninjabrainbot.model.domainmodel.IDataComponent;
import ninjabrainbot.model.domainmodel.IDomainModel;
import ninjabrainbot.model.domainmodel.IDomainModelComponent;
import ninjabrainbot.model.domainmodel.IListComponent;
import ninjabrainbot.model.domainmodel.InferredComponent;
import ninjabrainbot.model.environmentstate.IEnvironmentState;

public class CalculatorManager implements ICalculatorManager, IDisposable {

	private ICalculator calculator;

	private final IObservableList<IEnderEyeThrow> throwSet;
	private final IObservable<IPlayerPosition> playerPosition;

	private final InferredComponent<ICalculatorResult> calculatorResult;

	private final TopPredictionProvider topPredictionProvider;

	private final DisposeHandler disposeHandler = new DisposeHandler();

	public CalculatorManager(IDomainModel domainModel, IEnvironmentState environmentState, IListComponent<IEnderEyeThrow> throwSet, IDataComponent<IPlayerPosition> playerPosition) {
		this.calculator = environmentState.calculator().get();
		this.throwSet = throwSet;
		this.playerPosition = playerPosition;

		calculatorResult = new InferredComponent<>(domainModel);

		disposeHandler.add(environmentState.calculator().subscribeInternal(this::setCalculator));
		disposeHandler.add(throwSet.subscribeInternal(this::onThrowSetModified));
		topPredictionProvider = disposeHandler.add(new TopPredictionProvider(domainModel, calculatorResult));
	}

	private void onThrowSetModified() {
		updateCalculatorResult();
	}

	private void updateCalculatorResult() {
		if (calculatorResult.get() != null) calculatorResult.get().dispose();
		calculatorResult.set(calculator.triangulate(throwSet.get(), playerPosition));
	}

	private void setCalculator(ICalculator calculator) {
		this.calculator = calculator;
		updateCalculatorResult();
	}

	@Override
	public IDomainModelComponent<ICalculatorResult> calculatorResult() {
		return calculatorResult;
	}

	@Override
	public IDomainModelComponent<ChunkPrediction> topPrediction() {
		return topPredictionProvider.topPrediction();
	}

	@Override
	public void dispose() {
		disposeHandler.dispose();
		if (calculatorResult.get() != null) calculatorResult.get().dispose();
	}
}
