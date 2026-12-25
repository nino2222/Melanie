# MELANIE

MELANIE learns from a target stream and one or more source streams. It gives more weight to classifiers that perform well on recent target examples. The example below shows what happens when the same 100 target examples are available with zero, one or two sources.

[Paper at IJCNN 2019](https://doi.org/10.1109/IJCNN.2019.8852024) · [Open access paper](https://arxiv.org/abs/1901.02052v2) · [Algorithm](src/Melanie.java) · [Datasets](DataSet/)

## Run the example

Install a **JDK 11 or later**. We tested JDK 11 and 21 on macOS. In a terminal, open the folder that contains `QuickStart.java` and run

```sh
java QuickStart.java
```

On the first run, the launcher downloads about 13.4 MiB from Maven Central, verifies each SHA-256 checksum and compiles the example. It keeps dependencies and build files in `.melanie/`. Subsequent runs work offline. You can use the JDK alone, without installing MOA or Maven separately.

The last line should start with **PASS**. The example uses Online Bagging with 10 Hoeffding trees, seed 1 and a forgetting factor of 0.9.

| Sources | Source rows | Correct target predictions | Target accuracy |
|---|---:|---:|---:|
| None | 0 | 92 / 100 | 92.00% |
| One | 10,000 | 93 / 100 | 93.00% |
| Two | 20,000 | 95 / 100 | 95.00% |

These numbers check one run on the bundled no-drift data. The paper averages stochastic methods over 30 runs and searches a parameter grid. The example does not reproduce the full paper.

## Try another stream

Run Online Boosting on a stream with an abrupt change after 100 target examples.

```sh
java QuickStart.java DataSet/AbruptDrift/ClassSize50/Output_Experiment2_50_1_m.arff boost 1 10 0.9
```

This run scores 195 of 200 target examples correctly (97.50%). It reports accuracy over the whole target stream. To run another experiment, replace the file or the settings below.

| Argument, in order | Meaning | Default when omitted |
|---|---|---|
| File | Path to an `_m.arff` file | Run the three checks above |
| Method | `bag` for Online Bagging or `boost` for Online Boosting | `bag` |
| Seed | Integer random seed for the base ensemble | 1 |
| Trees | Positive number of trees per ensemble | 10 |
| Theta | Forgetting factor between 0 and 1 | 0.9 |

If you supply a later argument, include the earlier ones too. Quote paths that contain spaces. The example prints results to the terminal and leaves the data unchanged.

## Choose or prepare a dataset

- Choose **`_m.arff`** for MELANIE. The first column is a numeric domain ID. Use 0 for the target and positive integers for sources. The last column is a binary nominal class. Keep all rows in arrival order.
- `_0_m.arff` keeps the domain column and contains only target examples. Use it to measure performance without transfer. The corresponding `_0_s.arff` omits that column for baseline learners.
- In `Output_Experiment1_50_2_m.arff`, 50 is the number of target examples per class and 2 is the number of sources. In ELEC2 and Weather, a folder such as `0.9` gives the nominal **source** fraction.
- For a custom stream, match the [example header and rows](DataSet/NoDrift/ClassSize50/Output_Experiment1_50_0_m.arff). Include a class label in every row and save the file with the suffix `_m.arff`.

## Understand the score

[TargetAccuracy.java](examples/TargetAccuracy.java) predicts before training on each row. Every row contributes to learning. Only target rows contribute to the reported accuracy. A target example with no votes counts as incorrect, following the original evaluator.

**If you use MOA directly**, its standard evaluation can include all 20,100 rows in the two-source example. That score answers a different question from accuracy on the 100 target rows. In the original MELANIE spreadsheet writer, `-i` counts target examples, `-u 1` selects the first output column and `-f` supplies the XLS path. The launcher bypasses the spreadsheet writer and reports the final cumulative target score without periodic resets or a sliding window.

The launcher uses the [published code](src/Melanie.java) unchanged. In this version, `accuracyOption` controls both the loss margin and the cutoff for voting. The separate `lamdaOption` has no effect on that loss calculation. See [DuEvaluateModel.java](src/Others/DuEvaluateModel.java) for the original evaluation routines.

## Troubleshooting

| Symptom | What to check |
|---|---|
| Java cannot find `QuickStart.java` | Open the repository root. Check that `java -version` and `javac -version` report JDK 11 or later. |
| The download fails | Check access to `repo.maven.apache.org`. The exact files and checksums are in [QuickStart.java](QuickStart.java). |
| The runner rejects an `_s.arff` file | Select the matching `_m.arff` stream that includes the domain column. |
| MOA cannot find `meta.Melanie` or rejects `-e` or `-r` | The supplied class is in the default package. MOA 2018.6.0 uses `-s` for OzaBag ensemble size. The example sets the seed through the Java API. |

## Citation

Honghui Du, Leandro L. Minku and Huiyu Zhou. [Multi-Source Transfer Learning for Non-Stationary Environments](https://doi.org/10.1109/IJCNN.2019.8852024). International Joint Conference on Neural Networks (IJCNN), 2019.
