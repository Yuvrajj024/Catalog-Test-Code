import java.io.*;
import java.math.BigInteger;
import java.util.*;

public class Main {

    static class Root {
        BigInteger x;
        BigInteger y;

        Root(BigInteger x, BigInteger y) {
            this.x = x;
            this.y = y;
        }
    }

    public static void main(String[] args) throws Exception {
        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
        StringBuilder jsonInput = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) {
            jsonInput.append(line.trim());
        }

        // Parse top-level JSON into a Map<String, Object>
        Map<String, Object> json = parseJSON(jsonInput.toString());

        // Extract "keys" safely
        Map<String, String> keys = castToMapStringString(json.get("keys"));

        int n = Integer.parseInt(keys.get("n"));
        int k = Integer.parseInt(keys.get("k"));

        List<Root> roots = new ArrayList<>();

        // Now extract roots (all keys except "keys")
        for (Map.Entry<String, Object> entry : json.entrySet()) {
            String key = entry.getKey();
            if (key.equals("keys")) continue;

            Map<String, String> valMap = castToMapStringString(entry.getValue());
            String baseStr = valMap.get("base");
            String valStr = valMap.get("value");

            int base = Integer.parseInt(baseStr);
            BigInteger y = new BigInteger(valStr, base);
            BigInteger x = new BigInteger(key); // Using the JSON key as x-value

            roots.add(new Root(x, y));
        }

        // Sort roots by x (key)
        roots.sort(Comparator.comparing(r -> r.x));

        // Use only first k roots
        List<Root> points = roots.subList(0, k);

        BigInteger[] coeffs = lagrangeInterpolation(points);

        System.out.println("Polynomial Coefficients (degree " + (k - 1) + "):");
        for (int i = 0; i < coeffs.length; i++) {
            System.out.println("a_" + i + " = " + coeffs[i]);
        }
    }

    // Cast Object to Map<String,String> safely
    @SuppressWarnings("unchecked")
    private static Map<String, String> castToMapStringString(Object obj) {
        if (!(obj instanceof Map)) throw new RuntimeException("Expected a Map but found: " + obj);
        Map<?, ?> rawMap = (Map<?, ?>) obj;
        Map<String, String> map = new HashMap<>();
        for (Map.Entry<?, ?> e : rawMap.entrySet()) {
            map.put(String.valueOf(e.getKey()), String.valueOf(e.getValue()));
        }
        return map;
    }

    // -- JSON parsing logic below --
    static Map<String, Object> parseJSON(String json) {
        json = json.trim();
        if (!json.startsWith("{") || !json.endsWith("}")) {
            throw new RuntimeException("Invalid JSON object");
        }
        json = json.substring(1, json.length() - 1).trim();

        List<String> entries = splitTopLevel(json);
        Map<String, Object> map = new HashMap<>();
        for (String entry : entries) {
            int colonIdx = entry.indexOf(':');
            if (colonIdx < 0) throw new RuntimeException("Invalid JSON entry: " + entry);

            String key = stripQuotes(entry.substring(0, colonIdx).trim());
            String val = entry.substring(colonIdx + 1).trim();

            if (val.startsWith("{")) {
                map.put(key, parseJSON(val));
            } else if (val.startsWith("\"") && val.endsWith("\"")) {
                map.put(key, stripQuotes(val));
            } else {
                map.put(key, val); // Number or other primitives as string
            }
        }
        return map;
    }

    static List<String> splitTopLevel(String s) {
        List<String> parts = new ArrayList<>();
        int braceCount = 0;
        int quoteCount = 0;
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' && (i == 0 || s.charAt(i - 1) != '\\')) {
                quoteCount = 1 - quoteCount; // toggle quote state
            }
            if (quoteCount == 0) {
                if (c == '{') braceCount++;
                else if (c == '}') braceCount--;
                else if (c == ',' && braceCount == 0) {
                    parts.add(current.toString());
                    current.setLength(0);
                    continue;
                }
            }
            current.append(c);
        }
        if (current.length() > 0) parts.add(current.toString());
        return parts;
    }

    static String stripQuotes(String s) {
        s = s.trim();
        if (s.startsWith("\"") && s.endsWith("\""))
            return s.substring(1, s.length() - 1);
        return s;
    }

    // Lagrange Interpolation implementation

    static BigInteger[] lagrangeInterpolation(List<Root> points) {
        int k = points.size();
        BigInteger[] result = new BigInteger[k];
        Arrays.fill(result, BigInteger.ZERO);

        for (int i = 0; i < k; i++) {
            BigInteger[] li = new BigInteger[] { BigInteger.ONE };
            BigInteger denom = BigInteger.ONE;
            BigInteger x_i = points.get(i).x;

            for (int j = 0; j < k; j++) {
                if (j == i) continue;
                BigInteger x_j = points.get(j).x;
                BigInteger[] factor = new BigInteger[] { x_j.negate(), BigInteger.ONE }; // (x - x_j)
                li = multiplyPolynomials(li, factor);
                denom = denom.multiply(x_i.subtract(x_j));
            }

            BigInteger y_i = points.get(i).y;

            for (int idx = 0; idx < li.length; idx++) {
                li[idx] = li[idx].multiply(y_i);
            }

            for (int idx = 0; idx < li.length; idx++) {
                li[idx] = li[idx].divide(denom);
            }

            result = addPolynomials(result, li);
        }

        return result;
    }

    static BigInteger[] addPolynomials(BigInteger[] p1, BigInteger[] p2) {
        int n = Math.max(p1.length, p2.length);
        BigInteger[] res = new BigInteger[n];
        for (int i = 0; i < n; i++) {
            BigInteger a = i < p1.length ? p1[i] : BigInteger.ZERO;
            BigInteger b = i < p2.length ? p2[i] : BigInteger.ZERO;
            res[i] = a.add(b);
        }
        return res;
    }

    static BigInteger[] multiplyPolynomials(BigInteger[] p1, BigInteger[] p2) {
        int n = p1.length, m = p2.length;
        BigInteger[] res = new BigInteger[n + m - 1];
        Arrays.fill(res, BigInteger.ZERO);
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < m; j++) {
                res[i + j] = res[i + j].add(p1[i].multiply(p2[j]));
            }
        }
        return res;
    }
}
