# Bitstream

A binary measurement workbench written in Java 17. Bitstream accepts an existing bit sequence, exposes its statistical bias and temporal structure, and applies the Von Neumann pair extractor. The browser interface is served by the JVM; no cloud service, JavaScript package manager or quantum processor is required.

![Bitstream workspace](docs/media/screenshot.png)

## The problem

A two-outcome quantum measurement produces a classical bit. Even if the physical preparation is intended to give equal probabilities, acquisition asymmetry, readout errors and preparation errors can change the observed distribution. A frequency near 50% alone does not establish randomness: the alternating sequence `01010101` is balanced but predictable.

Bitstream is intended for preliminary examination of such records. It helps an experimenter inspect a sample, measure its bias, remove constant marginal bias under a specific independence assumption and export the transformed sequence for further analysis. It can also inspect ordinary classical binary records. It cannot determine whether a sample was obtained from a quantum device.

## Getting started

Java 17 or later is required. The compiled application is in `dist/app.jar`.

Run `run.bat` on Windows, or `sh run.sh` on Linux and macOS. The program prints its loopback URL and attempts to open the browser. If a browser does not launch, copy that URL into an existing browser. Stop the server with Ctrl+C in its terminal.

The source can be rebuilt with `build.bat` or `sh build.sh` using a JDK. The frontend has no compilation step.

## Working with a measurement

1. Choose **Arquivo real** to drop a TXT or CSV containing one column of bits or a raw sequence. Alternatively, choose **Colar sequência** and paste the data. There must be no header, timestamps or count labels. For example, `01, 10, 00, 11, 1` is accepted.
2. Choose **Gerar exemplo** to prepare a reproducible Bernoulli experiment. The slider sets the probability of observing a one. The seed can be changed under the reproducibility controls. This mode uses Java's `Random`, not a quantum source.
3. Analyze the sequence. Navigate the digital trace, select a pair, inspect its output and compare the two sample distributions. The bit maps cover the selected raw segment and the corresponding extracted pairs.
4. Export the extracted sequence as TXT or the statistics as CSV. The original input is not modified.

The parser accepts 2 to 100,000 bits, with whitespace, comma or semicolon separators. All other characters are rejected.

## Pair extraction

For independent identically distributed bits with probability $p$ of one, the two mixed pairs have equal probabilities:

$$P(01)=(1-p)p,\qquad P(10)=p(1-p).$$

The extractor retains only mixed pairs. Its output convention is `01` to `0`, `10` to `1`, with `00` and `11` discarded. Pairs do not overlap, and an odd trailing bit is ignored.

```
input        01  10  00  11  1
pair output   0   1   ∅   ∅  ∅
result       01
```

The expected acceptance probability per pair is $2p(1-p)$, so the expected output per input bit is $p(1-p)$. Under the ideal assumptions, even a perfectly balanced input yields only one output bit per four input bits on average. This is a deliberate tradeoff, not a processing error.

The implementation walks the sequence exactly once and keeps the output in a preallocated builder:

```java
for (int i = 0; i + 1 < input.length(); i += 2) {
    char a = input.charAt(i), b = input.charAt(i + 1);
    if (a == b) discarded++;
    else output.append(a);
}
```

See [`Engine.extract`](src/main/java/Engine.java). Runtime is linear in the input length. Output memory is bounded by half the input length. The parser also uses a single pass, avoiding regex replacement of the complete record.

## Interpreting the measurements

**Fraction of ones.** The estimate $\hat p=n_1/n$ describes the sample's marginal distribution. A value near one half is desirable for an unbiased binary source, but is not proof of independence.

**Marginal min-entropy.** The application reports $-\log_2(\max(\hat p,1-\hat p))$ bits. This is a plug-in estimate based only on frequencies, not a conservative entropy bound and not entropy conditioned on adversarial knowledge.

**Lag-one autocorrelation.** The numerator sums products of adjacent centered bits and the denominator sums squared centered bits. A constant sequence has zero denominator, so the interface displays the correlation as undefined. Correlation near zero does not exclude higher-order dependencies.

**Runs.** A run is a contiguous segment of equal bits. Counting runs provides a basic view of switching behavior without making a statistical significance claim.

**Deviation from 50%.** The z statistic compares the observed number of ones with the expected count under independent fair sampling. The application reports the statistic, not a hypothesis-test decision. It should not be interpreted as a calibrated significance measure when independence fails.

## Reproducible example

Select the built-in example: 4,096 bits, probability 0.58 and seed 42. The JVM produces 2,315 ones (56.52%). Of the 2,048 complete pairs, 1,071 are discarded and 977 output bits remain. There are 489 ones in the output (50.05%).

This demonstrates marginal debiasing under a deliberately independent model. It does not establish a quantum advantage or prove the output suitable for a cryptographic key.

## Code organization

```
src/main/java/
    Engine.java       parsing, generation, extraction, descriptive statistics
    Main.java         local HTTP server and request validation
src/main/resources/
    index.html        acquisition, waveform, pair inspector, maps and exports
examples/
    bits.txt          sample input
dist/app.jar         compiled application
docs/media/          interface capture
```

`Main` binds `HttpServer` to `127.0.0.1` on an available port. The bundled HTML is returned on `GET /`. A form-encoded `POST /api/run` request carries either imported bits or model parameters. The Java engine returns the original and extracted strings, both statistical summaries, the discarded-pair count and the unpaired-bit count. The browser renders a bounded viewport into the returned record and generates downloads locally. There is no database or remote API.

The server validates its Host header, checks Origin when present, limits requests to 500,000 encoded bytes and uses a restrictive content security policy. These controls are intended for a local desktop application, not for exposing the server publicly.

## Boundaries

The Von Neumann procedure assumes a constant probability and independence within the relevant pairs. Temporal correlations and nonstationary biases can survive extraction. Real quantum entropy assessment requires a characterized source, validated statistical methods, appropriate entropy bounds and a cryptographic conditioning design. Bitstream is an inspection and teaching tool, not a certified random-number generator.

The Java engine and browser workflow were checked locally, including odd-length inputs, rejected pairs, importing a file and exporting a known sequence. Browser checks used an isolated bridge to the live Java backend because direct browser navigation to the local server was blocked in the development environment. Native Windows execution and measurements from physical quantum hardware were not checked.

## Further reading

John von Neumann, *Various Techniques Used in Connection with Random Digits*, 1951.

NIST SP 800-90B, *Recommendation for the Entropy Sources Used for Random Bit Generation*, 2018. The application is not an implementation of the certification procedure described there.
