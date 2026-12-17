package ua.studyplanner.prediction.experiment;

import java.util.*;

public final class DecisionTree implements Regressor {
    private final int maxDepth, minLeaf;
    public DecisionTree() { this(4, 3); }
    public DecisionTree(int maxDepth, int minLeaf) { this.maxDepth = maxDepth; this.minLeaf = Math.max(1, minLeaf); }
    @Override public String name() { return "TREE"; }

    @Override public Fitted fit(double[][] x, double[] y) {
        var indices = new int[x.length];
        for (int i = 0; i < indices.length; i++) indices[i] = i;
        Node root = build(x, y, indices, 0);
        return root::predict;
    }

    private static final class Node {
        int feature = -1; double threshold, value; Node left, right;
        double predict(double[] x) {
            return feature < 0 ? value : (x[feature] <= threshold ? left : right).predict(x);
        }
    }

    private Node build(double[][] x, double[] y, int[] idx, int depth) {
        var node = new Node();
        double mean = 0; for (int i : idx) mean += y[i]; mean /= idx.length;
        node.value = mean;
        if (depth >= maxDepth || idx.length < 2 * minLeaf) return node;
        double parent = 0; for (int i : idx) parent += (y[i] - mean) * (y[i] - mean);
        if (parent < 1e-12) return node;
        double bestGain = 1e-9; int bestFeature = -1; double bestThreshold = 0;
        int d = x[0].length;
        for (int f = 0; f < d; f++) {
            final int feature = f;
            var sorted = Arrays.stream(idx).boxed().sorted(Comparator.comparingDouble(i -> x[i][feature])).mapToInt(Integer::intValue).toArray();
            double total = 0; for (int i : sorted) total += y[i];
            double leftSum = 0, leftSq = 0, totalSq = 0; for (int i : sorted) totalSq += y[i] * y[i];
            for (int k = 0; k < sorted.length - 1; k++) {
                int i = sorted[k];
                leftSum += y[i]; leftSq += y[i] * y[i];
                int nl = k + 1, nr = sorted.length - nl;
                if (nl < minLeaf || nr < minLeaf) continue;
                if (x[sorted[k]][feature] == x[sorted[k + 1]][feature]) continue;
                double rightSum = total - leftSum, rightSq = totalSq - leftSq;
                double sse = (leftSq - leftSum * leftSum / nl) + (rightSq - rightSum * rightSum / nr);
                double gain = parent - sse;
                if (gain > bestGain) {
                    bestGain = gain; bestFeature = feature;
                    bestThreshold = (x[sorted[k]][feature] + x[sorted[k + 1]][feature]) / 2;
                }
            }
        }
        if (bestFeature < 0) return node;
        var left = new ArrayList<Integer>(); var right = new ArrayList<Integer>();
        for (int i : idx) (x[i][bestFeature] <= bestThreshold ? left : right).add(i);
        node.feature = bestFeature; node.threshold = bestThreshold;
        node.left = build(x, y, left.stream().mapToInt(Integer::intValue).toArray(), depth + 1);
        node.right = build(x, y, right.stream().mapToInt(Integer::intValue).toArray(), depth + 1);
        return node;
    }
}
