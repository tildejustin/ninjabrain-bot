package ninjabrainbot.model.datastate.common;

import ninjabrainbot.event.DisposeHandler;
import ninjabrainbot.event.IDisposable;
import ninjabrainbot.model.datastate.IDataState;
import ninjabrainbot.model.datastate.calculator.ICalculatorResult;
import ninjabrainbot.model.domainmodel.IDomainModel;
import ninjabrainbot.model.domainmodel.IDomainModelComponent;
import ninjabrainbot.model.domainmodel.InferredComponent;

public class ResultTypeProvider implements IDisposable {

	private final InferredComponent<ResultType> resultType;

	private final IDomainModelComponent<ICalculatorResult> calculatorResult;
	private final IDomainModelComponent<IPlayerPosition> playerPosition;

	private final DisposeHandler disposeHandler = new DisposeHandler();

	public ResultTypeProvider(IDataState dataState, IDomainModel domainModel) {
		resultType = new InferredComponent<>(domainModel, ResultType.NONE);
		calculatorResult = dataState.calculatorResult();
		playerPosition = dataState.playerPosition();

		disposeHandler.add(calculatorResult.subscribeInternal(this::updateResultType));
		disposeHandler.add(playerPosition.subscribeInternal(this::updateResultType));
	}

	public IDomainModelComponent<ResultType> resultType() {
		return resultType;
	}

	private ResultType getExpectedResultType() {
		if (calculatorResult.get() != null && calculatorResult.get().success())
			return ResultType.TRIANGULATION;

		if (calculatorResult.get() != null)
			return ResultType.FAILED;

		return ResultType.NONE;
	}

	private void updateResultType() {
		resultType.set(getExpectedResultType());
	}

	@Override
	public void dispose() {
		disposeHandler.dispose();
	}
}
