/*
 * JaamSim Discrete Event Simulation
 * Copyright (C) 2021-2022 JaamSim Software Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.jaamsim.basicsim;

import java.util.ArrayList;

import com.jaamsim.events.EventTraceListener;
import com.jaamsim.input.InputErrorException;

/**
 * An individual run for a simulation model.
 * @author Harry King
 *
 */
public class SimRun implements RunListener {
	private final Scenario scen;
	private final int replicationNumber;
	private JaamSimModel simModel;        // simulation model to be executed
	private ArrayList<Double> runOutputValues;
	private ArrayList<String> runOutputStrings;
	private ArrayList<String> runParameterStrings;
	private String errorMessage;
	double err_seconds = 0.0d;
	String err_source = "";
	int err_pos = -1;

	/**
	 * Constructs a SimRun object for the given scenario and replications numbers.
	 * @param scene - scenario number for the run
	 * @param rep - replication number for the run
	 * @param l - listens for the end of the run
	 */
	public SimRun(int rep, Scenario s) {
		replicationNumber = rep;
		scen = s;
	}

	public JaamSimModel getJaamSimModel() {
		return simModel;
	}

	public Scenario getScenario() {
		return scen;
	}

	public int getReplicationNumber() {
		return replicationNumber;
	}

	public boolean isError() {
		return errorMessage != null;
	}

	public String getErrorMessage() {
		return errorMessage;
	}

	/**
	 * Starts the simulation model run on a new thread. The model must be configured
	 * already and may have been used for a previous run.
	 *
	 * @param sm - pre-configured simulation model
	 */
	public void start(JaamSimModel sm, EventTraceListener trc) {
		simModel = sm;
		// Reset the scenario and replication numbers
		simModel.setScenarioNumber(scen.getScenarioNumber());
		simModel.setReplicationNumber(getReplicationNumber());

		// Start the run
		simModel.start(this, trc);
	}

	@Override
	public void runEnded() {
		double simTime = simModel.getSimTime();
		runOutputValues = simModel.getSimulation().getRunOutputValues(simTime);
		runOutputStrings = simModel.getSimulation().getRunOutputStrings(simTime);
		runParameterStrings = simModel.getSimulation().getRunParameterStrings(simTime);
		scen.runEnded(this);
	}

	@Override
	public void handleRuntimeError(JaamSimModel sm, Throwable t) {
		double simTime = sm.getSimTime();
		sm.logMessage("Runtime error in replication %s of scenario %s at time %f s:",
				sm.getReplicationNumber(), sm.getScenarioNumber(), simTime);
		sm.logMessage("%s", t.getLocalizedMessage());

		// Stack trace for the root cause
		Throwable rootCause = t;
		while (rootCause.getCause() != null && rootCause.getCause() != rootCause) {
			rootCause = rootCause.getCause();
		}
		sm.logMessage("Stack trace:");
		sm.logStackTrace(rootCause);
		sm.logMessage("");

		err_seconds = simTime;
		if (t instanceof InputErrorException) {
			err_source = ((InputErrorException) t).source;
			err_pos = ((InputErrorException) t).position;
		}
		if (t instanceof ErrorException) {
			err_source = ((ErrorException) t).source;
			err_pos = ((ErrorException) t).position;
		}
		runParameterStrings = sm.getSimulation().getRunParameterStrings(simTime);
		errorMessage = t.getLocalizedMessage();
		if (errorMessage == null)
			errorMessage = "";
		scen.runEnded(this);
	}

	public ArrayList<Double> getRunOutputValues() {
		return runOutputValues;
	}

	public ArrayList<String> getRunOutputStrings() {
		return runOutputStrings;
	}

	public ArrayList<String> getRunParameterStrings() {
		return runParameterStrings;
	}

	public double getProgress() {
		Simulation simulation = simModel.getSimulation();
		if (simulation == null)
			return 0.0d;
		double simTime = simModel.getSimTime();
		return simulation.getProgress(simTime);
	}

}
