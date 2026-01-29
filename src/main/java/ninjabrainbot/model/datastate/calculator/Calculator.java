package ninjabrainbot.model.datastate.calculator;

import java.util.ArrayList;
import java.util.List;

import ninjabrainbot.event.IObservable;
import ninjabrainbot.event.IReadOnlyList;
import ninjabrainbot.io.preferences.enums.McVersion;
import ninjabrainbot.model.datastate.common.IPlayerPosition;
import ninjabrainbot.model.datastate.endereye.IEnderEyeThrow;
import ninjabrainbot.model.datastate.statistics.Posterior;
import ninjabrainbot.model.datastate.statistics.Prior;
import ninjabrainbot.model.datastate.stronghold.Chunk;
import ninjabrainbot.model.datastate.stronghold.Ring;
import ninjabrainbot.model.environmentstate.CalculatorSettings;
import ninjabrainbot.model.environmentstate.StandardDeviationSettings;
import ninjabrainbot.util.Coords;
import ninjabrainbot.util.Logger;
import ninjabrainbot.util.Pair;

public class Calculator implements ICalculator {

	private final int numberOfReturnedPredictions;
	private final boolean useAdvancedStatistics;
	private final McVersion mcVersion;
	private final StandardDeviationSettings standardDeviationSettings;

	public Calculator(CalculatorSettings calculatorSettings, StandardDeviationSettings standardDeviationSettings) {
		numberOfReturnedPredictions = calculatorSettings.numberOfReturnedPredictions;
		useAdvancedStatistics = calculatorSettings.useAdvancedStatistics;
		mcVersion = calculatorSettings.mcVersion;
		this.standardDeviationSettings = standardDeviationSettings;
	}

	@Override
	public ICalculatorResult triangulate(IReadOnlyList<IEnderEyeThrow> eyeThrows, IObservable<IPlayerPosition> playerPos) {
		if (eyeThrows.size() == 0)
			return null;
		long t0 = System.currentTimeMillis();
		// Calculate posteriors
		Posterior posterior = new Posterior(eyeThrows, standardDeviationSettings, useAdvancedStatistics, mcVersion);
		Logger.log("Time to triangulate: " + (System.currentTimeMillis() - t0) / 1000f + " seconds.");
		return new CalculatorResult(posterior, eyeThrows, playerPos, numberOfReturnedPredictions, mcVersion);
	}

	public Posterior getPosterior(IReadOnlyList<IEnderEyeThrow> eyeThrows) {
		if (eyeThrows.size() == 0)
			return null;
		return new Posterior(eyeThrows, standardDeviationSettings, useAdvancedStatistics, mcVersion);
	}

	private double getHighrollProbability(double x, double z, int distanceThreshold) {
		double probability = 0;
		Prior prior;
		prior = new Prior((int) x * 8 / 16, (int) z * 8 / 16, distanceThreshold / 16 + 1);
		for (Chunk c : prior.getChunks()) {
			double dx = x * 8 - c.x * 16 + 8;
			double dz = z * 8 - c.z * 16 + 8;
			if (dx * dx + dz * dz < distanceThreshold * distanceThreshold)
				probability += c.weight;
		}
		return probability;
	}

	private double getAverageDistance(double netherX, double netherZ, double rdPhi, double dR) {
		Pair<Ring, Ring> rings = Ring.getClosestRings(netherX / 2.0, netherZ / 2.0);
		Ring ring = rings.fst;
		Ring ring2 = rings.snd;
		double sectionAngle = 2 * Math.PI / ring.numStrongholds;
		double sectionAngle2 = 2 * Math.PI / ring2.numStrongholds;
		double ringThickness = ring.outerRadius - ring.innerRadius;
		double dPhi = rdPhi / ring.innerRadius;
		int nPhi = (int) (sectionAngle / dPhi);
		dPhi = sectionAngle / nPhi;
		int nR = (int) (ringThickness / dR);
		dR = ringThickness / nR;
		double phi0 = phi(netherX, netherZ);
		double z = netherZ / 2.0; // Chunk
		double x = netherX / 2.0; // Chunk
		double integral = 0;
		for (int i = 0; i < nPhi; i++) {
			double phi = phi0 - sectionAngle / 2.0 + i * dPhi;
			for (int j = 0; j < nR; j++) {
				double r = ring.innerRadius + (j + 0.5) * dR;
				double d = distance(x, z, phi, r);
				// Approximate the non-closest strongholds using uniform distributions,
				// works well if they are far, which they should be if they are not the closest
				// stronghold
				ArrayList<Uniform> otherStrongholds = new ArrayList<Uniform>();
				otherStrongholds.add(getStrongholdDistr(x, z, phi + sectionAngle, ring));
				otherStrongholds.add(getStrongholdDistr(x, z, phi - sectionAngle, ring));
				int i2 = i % 5 - 2;
				double phi2 = phi0 + i2 / 5.0 * sectionAngle2;
				otherStrongholds.add(getStrongholdDistr(x, z, phi2, ring2));
				otherStrongholds.add(getStrongholdDistr(x, z, phi2 + sectionAngle2, ring2));
				otherStrongholds.add(getStrongholdDistr(x, z, phi2 - sectionAngle2, ring2));
				Pair<Double, Double> pair = approxAverageDist(otherStrongholds, d);
				integral += (d * (1.0 - pair.fst) + pair.snd * pair.fst) / (nPhi * nR);
			}
		}
		return integral;
	}

	private double phi(double x, double z) {
		return -Math.atan2(x, z);
	}

	private class Uniform {
		public final double a;
		public final double b;

		public Uniform(double a, double b) {
			this.a = a;
			this.b = b;
		}
	}

	private Uniform getStrongholdDistr(double x, double z, double phi, Ring ring) {
		double min = distance(x, z, phi, ring.innerRadius);
		double max = distance(x, z, phi, ring.outerRadius);
		return min < max ? new Uniform(min, max) : new Uniform(max, min);
	}

	private Pair<Double, Double> approxAverageDist(List<Uniform> distributions, double maxDist) {
		ArrayList<Double> discontinuitites = new ArrayList<Double>();
		for (Uniform u : distributions) {
			if (u.a < maxDist) {
				discontinuitites.add(u.a);
				if (u.b < maxDist)
					discontinuitites.add(u.b);
			}
		}
		discontinuitites.add(maxDist);
		discontinuitites.sort((x1, x2) -> Double.compare(x1, x2));
		double cumulativeProb = 0;
		double expectedDistance = 0;
		for (int j = 1; j < discontinuitites.size(); j++) {
			int i = j - 1;
			double lower = discontinuitites.get(i);
			double upper = discontinuitites.get(j);
			double center = (lower + upper) / 2.0;
			double complementary_prob = 1.0;
			double n = 0;
			for (Uniform u : distributions) {
				if (center > u.a && center < u.b) {
					// Distribution is in interval
					complementary_prob *= (u.b - upper) / (u.b - lower);
					n += (upper - lower) / (u.b - lower);
				}
			}
			double prob = (1.0 - cumulativeProb) * (1.0 - complementary_prob);
			cumulativeProb += prob;
			double ev = (upper + n * lower) / (n + 1); // Approximation
			expectedDistance += prob * ev;
		}
		return new Pair<Double, Double>(cumulativeProb, cumulativeProb > 0 ? expectedDistance / cumulativeProb : 0);
	}

	private double distance(double x, double z, double phi, double r) {
		double dx = x + r * Math.sin(phi);
		double dz = z - r * Math.cos(phi);
		return Math.sqrt(dx * dx + dz * dz);
	}

}
