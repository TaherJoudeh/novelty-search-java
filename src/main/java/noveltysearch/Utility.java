package main.java.noveltysearch;

/**
 * Utility class for vector operations.
 */
public class Utility {

	/**
	 * Subtracts vec2 from vec1 element-wise.
	 * 
	 * @param vec1 first vector
	 * @param vec2 second vector
	 * @return vec1 - vec2, or null if invalid inputs
	 */
	public static double[] subVecs(double[] vec1, double[] vec2) {

		if (vec1 == null || vec2 == null)
			return null;
		if (vec1.length != vec2.length)
			return null;

		int length = vec1.length;
		double[] res = new double[length];

		for (int i = 0; i < length; i++)
			res[i] = vec1[i] - vec2[i];

		return res;

	}

	/**
	 * Calculates the Euclidean distance (magnitude) of a vector.
	 * 
	 * @param vec the vector
	 * @return the Euclidean distance
	 */
	public static double disVec(double[] vec) {

		double res = 0;

		for (int i = 0; i < vec.length; i++)
			res += vec[i] * vec[i];

		return Math.sqrt(res);

	}

}