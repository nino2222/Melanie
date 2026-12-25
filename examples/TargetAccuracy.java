import com.yahoo.labs.samoa.instances.Instance;
import java.io.*;
import java.nio.file.*;
import java.util.Locale;
import moa.classifiers.AbstractClassifier;
import moa.classifiers.meta.OzaBag;
import moa.classifiers.meta.OzaBoost;
import moa.core.DoubleVector;
import moa.streams.ArffFileStream;

/** Test before training. Every domain provides training data. Only domain 0 contributes to accuracy. */
public class TargetAccuracy {
    private static final String EXAMPLE = "DataSet/NoDrift/ClassSize50/Output_Experiment1_50_";
    private static final String USAGE = "Usage: java QuickStart.java [FILE_m.arff [bag|boost [SEED [TREES [THETA]]]]]";

    private static void evaluate(String name, String method, int seed, int size, double theta,
                                 int expected, int expectedSources) throws Exception {
        Path file = Path.of(name);
        if (!Files.isRegularFile(file)) throw new IOException("Cannot find " + file);
        if (!name.endsWith("_m.arff")) throw new IOException("Choose an _m.arff file with a domain ID in column 1.");
        ArffFileStream stream = new ArffFileStream(file.toString(), -1);
        var header = stream.getHeader();
        if (header.numAttributes() < 3 || !header.attribute(0).isNumeric()
                || !header.classAttribute().isNominal() || header.numClasses() != 2)
            throw new IOException("Expected a numeric domain ID, features and a binary nominal class.");

        AbstractClassifier base = method.equals("bag") ? new OzaBag() : new OzaBoost();
        base.getOptions().getOption("ensembleSize").setValueViaCLIString(Integer.toString(size));
        base.setRandomSeed(seed);
        Melanie model = new Melanie();
        model.baseLearnerOption.setCurrentObject(base);
        model.thetaOption.setValue(theta);
        // Keep the original algorithm and bypass its optional spreadsheet writer and periodic resets.
        model.instanceSizeOption.setValue(Integer.MAX_VALUE);
        model.concpetOption.setValue(Integer.MAX_VALUE);
        model.prepareForUse();
        model.setModelContext(header);

        int source = 0, target = 0, correct = 0;
        while (stream.hasMoreInstances()) {
            Instance x = stream.nextInstance().getData();
            double domain = x.value(0);
            double label = x.value(x.numAttributes() - 1);
            if (!Double.isFinite(domain) || domain < 0 || domain != (int) domain || !(label == 0 || label == 1))
                throw new IOException("Invalid domain or class at row " + (source + target + 1));
            double[] votes = model.getVotesForInstance(x);
            if (domain == 0) {
                target++;
                // Like DuEvaluateModel, count an empty vote as incorrect.
                if (new DoubleVector(votes).maxIndex() == (int) label) correct++;
            } else source++;
            model.trainOnInstance(x);
        }
        if (target == 0) throw new IOException("No target examples. Use numeric domain ID 0 for the target.");
        double accuracy = (double) correct / target;
        if (model.evaluateModel.getNumOfExamplesReceived() != target
                || Math.abs(model.evaluateModel.getResults().get(target - 1) - accuracy) > 1e-10)
            throw new IllegalStateException("Target score disagrees with the repository evaluator.");
        System.out.printf(Locale.ROOT, "%s  |  source rows %d  |  target %d/%d correct  |  %.2f%%%n",
            file.getFileName(), source, correct, target, 100 * accuracy);
        if (expected >= 0 && (target != 100 || correct != expected || source != expectedSources))
            throw new IllegalStateException("Example result changed. Check the dataset and code versions.");
    }

    public static void main(String[] args) {
        try {
            if (args.length == 0) {
                System.out.println("MELANIE / Online Bagging / seed 1 / 10 trees / theta 0.9");
                int[] expected = {92, 93, 95};
                for (int s = 0; s <= 2; s++)
                    evaluate(EXAMPLE + s + "_m.arff", "bag", 1, 10, 0.9, expected[s], 10000 * s);
                System.out.println("PASS: all three target accuracies match the example.");
                return;
            }
            if (args[0].equals("--help")) { System.out.println(USAGE); return; }
            String method = args.length > 1 ? args[1] : "bag";
            int seed = args.length > 2 ? Integer.parseInt(args[2]) : 1;
            int size = args.length > 3 ? Integer.parseInt(args[3]) : 10;
            double theta = args.length > 4 ? Double.parseDouble(args[4]) : 0.9;
            if (args.length > 5 || !(method.equals("bag") || method.equals("boost"))
                    || size < 1 || !(theta >= 0 && theta <= 1))
                throw new IllegalArgumentException("Use bag or boost, a positive tree count and theta in [0,1].");
            System.out.println("MELANIE / " + method + " / seed " + seed + " / " + size + " trees / theta " + theta);
            evaluate(args[0], method, seed, size, theta, -1, -1);
        } catch (Exception e) {
            System.err.println("Cannot run the example. " + e);
            System.err.println(USAGE);
            System.exit(1);
        }
    }
}
