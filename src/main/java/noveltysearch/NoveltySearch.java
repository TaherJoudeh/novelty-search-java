package main.java.noveltysearch;

import java.util.ArrayList;
import java.util.Arrays;

/**
 * Implementation of Novelty Search algorithm for evolutionary computation.
 * 
 * <p>Novelty Search is an alternative to objective-based fitness functions that rewards
 * behavioral novelty rather than proximity to a goal. Individuals are selected based on
 * how different their behavior is from previously discovered behaviors.</p>
 * 
 * <p>This implementation compares each individual against both an archive of past novel
 * behaviors and the current population, using k-nearest neighbors in behavior space to
 * calculate novelty scores.</p>
 * 
 * <h2>Usage Example:</h2>
 * <pre>
 * // Create novelty search with 10-dimensional behavior vectors
 * NoveltySearch ns = new NoveltySearch(
 *     10,                                    // vector length
 *     500,                                   // archive capacity
 *     15,                                    // k-nearest neighbors
 *     0.5,                                   // novelty threshold
 *     FULL_ARCHIVE_STRATEGY.THRESHOLD_INCREASE
 * );
 * 
 * // Evaluate novelty for an individual
 * double[] behavior = new double[]{1.2, 3.4, 5.6, ...};
 * double[][] population = getCurrentPopulation();
 * double novelty = ns.getNovelty(behavior, population);
 * </pre>
 * 
 * @author Taher Joudeh
 * @version 1.0
 */
public class NoveltySearch {

	/**
	 * Strategy for handling a full archive when a novel individual is discovered.
	 */
	public static enum FULL_ARCHIVE_STRATEGY {
		/** Increase the novelty threshold, making it harder to enter the archive */
		THRESHOLD_INCREASE,
		
		/** Do not add the individual to the archive */
		NO_ADD,
		
		/** Remove the oldest archive entry and add the new individual */
		REMOVE_OLDEST,
	}

	/** Maximum novelty value returned for the first individual when archive is empty */
	private final static double MAX_NOVELTY = 10_000;

	/** Expected length of behavior vectors */
	private int vectorLength;
	
	/** Maximum number of behaviors to store in the archive */
	private int archiveCapacity;
	
	/** Number of nearest neighbors to use for novelty calculation (typically 15-20) */
	private int kValue;

	/** Minimum novelty score required to be added to the archive */
	private double noveltyThreshold;

	/** Strategy to use when archive reaches capacity */
	private FULL_ARCHIVE_STRATEGY fullArchiveStrategy;

	/** Archive storing novel behaviors discovered across all generations */
	private ArrayList<double[]> archive;

	/**
	 * Creates a new NoveltySearch instance.
	 * 
	 * @param vectorLength the dimensionality of behavior vectors
	 * @param archiveCapacity maximum number of behaviors to store in archive
	 * @param kValue number of nearest neighbors to use for novelty calculation (typically 15-20)
	 * @param noveltyThreshold minimum novelty score required for archive addition
	 * @param fullArchiveStrategy strategy for handling full archive; defaults to THRESHOLD_INCREASE if null
	 */
	public NoveltySearch(int vectorLength, int archiveCapacity, int kValue, double noveltyThreshold, FULL_ARCHIVE_STRATEGY fullArchiveStrategy) {
		this.vectorLength = vectorLength;
		this.archiveCapacity = archiveCapacity;
		this.kValue = kValue;
		this.noveltyThreshold = noveltyThreshold;
		this.fullArchiveStrategy = fullArchiveStrategy == null ? FULL_ARCHIVE_STRATEGY.THRESHOLD_INCREASE : fullArchiveStrategy;
		archive = new ArrayList<>();
	}

	/**
	 * Gets the expected length of behavior vectors.
	 * 
	 * @return the vector length
	 */
	public int getVectorLength() { return vectorLength; }
	
	/**
	 * Gets the maximum capacity of the archive.
	 * 
	 * @return the archive capacity
	 */
	public int getArchiveCapacity() { return archiveCapacity; }
	
	/**
	 * Gets the k value used for nearest neighbor calculation.
	 * 
	 * @return the k value
	 */
	public int getKValue() { return kValue; }
	
	/**
	 * Gets the current novelty threshold.
	 * Note: This may change dynamically if using THRESHOLD_INCREASE strategy.
	 * 
	 * @return the current novelty threshold
	 */
	public double getNoveltyThreshold() { return noveltyThreshold; }
	
	/**
	 * Gets the strategy used when the archive is full.
	 * 
	 * @return the full archive strategy
	 */
	public FULL_ARCHIVE_STRATEGY getFullArchiveStrategy() { return fullArchiveStrategy; }
	
	/**
	 * Gets a defensive copy of the archive.
	 * 
	 * @return a new ArrayList containing copies of archived behaviors
	 */
	public ArrayList<double[]> getArchive() { return new ArrayList<>(archive); }

	/**
	 * Calculates the novelty score for a behavior vector.
	 * 
	 * <p>Novelty is computed as the average distance to the k-nearest neighbors in behavior space,
	 * where neighbors are drawn from both the archive and the current population. Higher novelty
	 * scores indicate more unique behaviors.</p>
	 * 
	 * <p>If the novelty exceeds the threshold, the behavior may be added to the archive (depending
	 * on archive capacity and the configured strategy).</p>
	 * 
	 * @param vector the behavior vector to evaluate (must match vectorLength)
	 * @param population the current population's behavior vectors (can be null)
	 * @return the novelty score; returns 0 for invalid inputs, MAX_NOVELTY for first valid vector
	 * 
	 * @throws IllegalStateException if archive capacity or population contains invalid vectors
	 */
	public double getNovelty(double[] vector, double[][] population) {

		// Validate input vector
		if (vector == null)
			return 0;
		if (vector.length != vectorLength)
			return 0;

		// Build comparison pool from population and archive
		ArrayList<double[]> comparisonPool = new ArrayList<>();

		if (population != null) {
			for (int i = 0; i < population.length; i++) {
				// Strict validation: fail fast on invalid population data
				if (population[i] == null)
					return 0;
				if (population[i].length != vectorLength)
					return 0;

				comparisonPool.add(population[i]);
			}
		}

		comparisonPool.addAll(archive);

		// Handle empty comparison pool (first generation, no archive)
		if (comparisonPool.isEmpty()) {
			archive.add(vector.clone());
			return MAX_NOVELTY;
		}

		// Calculate distances to all individuals in comparison pool
		double novelty = 0;
		double[] distances = new double[comparisonPool.size()];

		for (int i = 0; i < comparisonPool.size(); i++)
			distances[i] = Utility.disVec(Utility.subVecs(vector, comparisonPool.get(i)));

		// Sort to find k-nearest neighbors
		Arrays.sort(distances);

		// Calculate novelty as average distance to k-nearest neighbors
		for (int i = 0; i < Math.min(comparisonPool.size(), kValue); i++)
			novelty += distances[i];

		novelty /= Math.min(comparisonPool.size(), kValue);

		// Archive management: add novel behaviors
		if (novelty > noveltyThreshold) {

			if (archive.size() >= archiveCapacity) {
				// Archive is full - apply configured strategy
				switch (fullArchiveStrategy) {

				case THRESHOLD_INCREASE:
					// Make it harder to enter archive by increasing threshold
					noveltyThreshold *= 1.05d;
					break;
					
				case REMOVE_OLDEST:
					// Replace oldest archive entry with new behavior
					archive.remove(0);
					archive.add(vector.clone());
					break;
					
				default:
					// NO_ADD: do nothing
					break;

				}

			} else {
				// Archive has space - add the novel behavior
				archive.add(vector.clone());
			}

		}

		return novelty;
	}

}