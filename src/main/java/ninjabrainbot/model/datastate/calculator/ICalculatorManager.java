package ninjabrainbot.model.datastate.calculator;

import ninjabrainbot.model.datastate.stronghold.ChunkPrediction;
import ninjabrainbot.model.domainmodel.IDomainModelComponent;

public interface ICalculatorManager {

	IDomainModelComponent<ICalculatorResult> calculatorResult();

	IDomainModelComponent<ChunkPrediction> topPrediction();

}
