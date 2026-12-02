import java.util.Map;
import java.util.Random;

/** Pair extraction and descriptive statistics for binary measurement records. */
public final class Engine {
    private static final int MAX_BITS = 100_000;

    private Engine() {}

    static String run(Map<String, String> parameters) {
        String bits = switch (parameters.getOrDefault("source", "import")) {
            case "model" -> generate(parameters);
            case "import" -> parse(parameters.getOrDefault("bits", ""));
            default -> throw new IllegalArgumentException("Unknown source.");
        };
        Extraction extracted = extract(bits);
        return "{\"raw\":\"" + bits + "\",\"clean\":\"" + extracted.bits +
            "\",\"before\":" + stats(bits) + ",\"after\":" + stats(extracted.bits) +
            ",\"discardedPairs\":" + extracted.discarded + ",\"unpaired\":" + bits.length() % 2 + "}";
    }

    private static String generate(Map<String, String> p) {
        int n = Integer.parseInt(p.getOrDefault("n", "4096"));
        double probability = Double.parseDouble(p.getOrDefault("p", "0.58"));
        long seed = Long.parseLong(p.getOrDefault("seed", "42"));
        validateLength(n);
        if (!Double.isFinite(probability) || probability < 0 || probability > 1) {
            throw new IllegalArgumentException("Probability must be between 0 and 1.");
        }
        Random random = new Random(seed);
        StringBuilder bits = new StringBuilder(n);
        for (int i = 0; i < n; i++) bits.append(random.nextDouble() < probability ? '1' : '0');
        return bits.toString();
    }

    private static String parse(String raw) {
        StringBuilder bits = new StringBuilder(Math.min(raw.length(), MAX_BITS));
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '0' || c == '1') {
                bits.append(c);
                if (bits.length() > MAX_BITS) validateLength(bits.length());
            } else if (!Character.isWhitespace(c) && c != ',' && c != ';') {
                throw new IllegalArgumentException("Use only 0, 1, whitespace, commas or semicolons; no header.");
            }
        }
        validateLength(bits.length());
        return bits.toString();
    }

    private static void validateLength(int n) {
        if (n < 2 || n > MAX_BITS) throw new IllegalArgumentException("Provide 2 to 100000 bits.");
    }

    private record Extraction(String bits, int discarded) {}

    private static Extraction extract(String input) {
        StringBuilder output = new StringBuilder(input.length() / 2);
        int discarded = 0;
        for (int i = 0; i + 1 < input.length(); i += 2) {
            char a = input.charAt(i), b = input.charAt(i + 1);
            if (a == b) discarded++;
            else output.append(a);
        }
        return new Extraction(output.toString(), discarded);
    }

    private static String stats(String s) {
        int n = s.length(), ones = 0, runs = n > 0 ? 1 : 0;
        for (int i = 0; i < n; i++) {
            if (s.charAt(i) == '1') ones++;
            if (i > 0 && s.charAt(i) != s.charAt(i - 1)) runs++;
        }
        double p = n == 0 ? 0 : (double) ones / n;
        double h = n == 0 ? 0 : -Math.log(Math.max(p, 1 - p)) / Math.log(2);
        double numerator = 0, denominator = 0;
        for (int i = 0; i < n; i++) {
            double centered = (s.charAt(i) - '0') - p;
            denominator += centered * centered;
            if (i > 0) numerator += centered * ((s.charAt(i - 1) - '0') - p);
        }
        double rho = denominator == 0 ? 0 : numerator / denominator;
        double z = n == 0 ? 0 : (ones - n * 0.5) / Math.sqrt(n * 0.25);
        return "{\"n\":" + n + ",\"ones\":" + ones + ",\"p\":" + p + ",\"h\":" + h +
            ",\"rho\":" + rho + ",\"runs\":" + runs + ",\"z\":" + z +
            ",\"correlationDefined\":" + (denominator > 0 && n > 1) + "}";
    }
}
