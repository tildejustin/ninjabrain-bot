package ninjabrainbot.gui.mainwindow.main;

import java.awt.CardLayout;
import java.awt.Dimension;

import ninjabrainbot.gui.components.panels.ResizablePanel;
import ninjabrainbot.gui.mainwindow.triangulation.BasicTriangulationPanel;
import ninjabrainbot.gui.mainwindow.triangulation.DetailedTriangulationPanel;
import ninjabrainbot.gui.style.StyleManager;
import ninjabrainbot.io.preferences.NinjabrainBotPreferences;
import ninjabrainbot.io.preferences.enums.MainViewType;
import ninjabrainbot.model.datastate.IDataState;
import ninjabrainbot.model.datastate.calculator.ICalculatorResult;
import ninjabrainbot.model.datastate.common.ResultType;
import ninjabrainbot.model.input.IButtonInputHandler;

public class MainTextArea extends ResizablePanel {

	private final String TRIANGULATION = "TRI", TRIANGULATION_DETAILED = "DET";

	private final NinjabrainBotPreferences preferences;

	final IDataState dataState;

	final BasicTriangulationPanel basicTriangulation;
	final DetailedTriangulationPanel detailedTriangulation;

	boolean idle;
	final CardLayout layout;

	public MainTextArea(StyleManager styleManager, IButtonInputHandler buttonInputHandler, NinjabrainBotPreferences preferences, IDataState dataState) {
		this.preferences = preferences;
		this.dataState = dataState;
		layout = new CardLayout();
		idle = true;
		setLayout(layout);
		setAlignmentX(0);
		basicTriangulation = new BasicTriangulationPanel(styleManager, preferences);
		detailedTriangulation = new DetailedTriangulationPanel(styleManager, preferences);
		add(basicTriangulation, TRIANGULATION);
		add(detailedTriangulation, TRIANGULATION_DETAILED);
		setOpaque(false);
		layout.show(this, preferences.view.get() == MainViewType.BASIC ? TRIANGULATION : TRIANGULATION_DETAILED);
		setupSubscriptions();

		setResult(dataState.calculatorResult().get());
		updateResult();
	}

	private void setupSubscriptions() {
		// Settings
		disposeHandler.add(preferences.showNetherCoords.whenModified().subscribeEDT(this::setNetherCoordsEnabled));
		disposeHandler.add(preferences.showAngleUpdates.whenModified().subscribeEDT(this::setAngleUpdatesEnabled));
		disposeHandler.add(preferences.view.whenModified().subscribeEDT(this::onViewTypeChanged));
		// Data state
		disposeHandler.add(dataState.calculatorResult().subscribeEDT(this::setResult));
		disposeHandler.add(dataState.resultType().subscribeEDT(this::updateResult));
	}

	private void onViewTypeChanged() {
		ICalculatorResult result = dataState.calculatorResult().get();
		if (preferences.view.get() == MainViewType.BASIC || (result != null && !result.success())) {
			basicTriangulation.setResult(result);
			basicTriangulation.updateColors();
		} else {
			detailedTriangulation.setResult(result);
			detailedTriangulation.updateColors();
		}
		updateResult();
	}

	private void updateResult() {
		ResultType resultType = dataState.resultType().get();
		idle = false;
		switch (resultType) {
			case NONE:
				layout.show(this, preferences.view.get() == MainViewType.BASIC ? TRIANGULATION : TRIANGULATION_DETAILED);
				idle = true;
				break;
			case FAILED:
				layout.show(this, TRIANGULATION);
				break;
			case TRIANGULATION:
				layout.show(this, preferences.view.get() == MainViewType.BASIC ? TRIANGULATION : TRIANGULATION_DETAILED);
		}
		revalidate();
		whenSizeModified.notifySubscribers(this);
	}

	private void setResult(ICalculatorResult result) {
		if (preferences.view.get() == MainViewType.BASIC || (result != null && !result.success())) {
			basicTriangulation.setResult(result);
			basicTriangulation.updateColors();
		} else {
			detailedTriangulation.setResult(result);
		}
	}

	private void setNetherCoordsEnabled(boolean b) {
		basicTriangulation.netherLabel.setVisible(b);
	}

	private void setAngleUpdatesEnabled(boolean b) {
		basicTriangulation.setAngleUpdatesEnabled(b);
		detailedTriangulation.setAngleUpdatesEnabled(b);
		whenSizeModified.notifySubscribers(this);
	}

	@Override
	public Dimension getPreferredSize() {
        if (preferences.view.get() == MainViewType.BASIC) {
			return basicTriangulation.getPreferredSize();
		} else {
			return detailedTriangulation.getPreferredSize();
		}
	}

	public boolean isIdle() {
		return idle;
	}

	@Override
	public void dispose() {
		super.dispose();
		detailedTriangulation.dispose();
		basicTriangulation.dispose();
	}

}
