import java.math.BigInteger;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

public class PolynomialSolver {

    static class Fraction {
        BigInteger num, den;

        Fraction(BigInteger n, BigInteger d) {
            if (d.equals(BigInteger.ZERO)) throw new ArithmeticException("Division by zero");
            if (d.signum() < 0) {
                n = n.negate();
                d = d.negate();
            }
            BigInteger g = n.gcd(d);
            num = n.divide(g);
            den = d.divide(g);
        }

        Fraction add(Fraction other) {
            return new Fraction(num.multiply(other.den).add(other.num.multiply(den)), den.multiply(other.den));
        }

        Fraction sub(Fraction other) {
            return new Fraction(num.multiply(other.den).subtract(other.num.multiply(den)), den.multiply(other.den));
        }

        Fraction mul(Fraction other) {
            return new Fraction(num.multiply(other.num), den.multiply(other.den));
        }

        Fraction div(Fraction other) {
            if (other.num.equals(BigInteger.ZERO)) throw new ArithmeticException("Division by zero");
            return new Fraction(num.multiply(other.den), den.multiply(other.num));
        }

        @Override
        public String toString() {
            if (den.equals(BigInteger.ONE)) return num.toString();
            return num + "/" + den;
        }
    }

    static Fraction[] solveVandermonde(BigInteger[] xs, BigInteger[] ys, int k) {
        Fraction[][] mat = new Fraction[k][k + 1];
        for (int i = 0; i < k; i++) {
            BigInteger v = BigInteger.ONE;
            for (int j = 0; j < k; j++) {
                mat[i][j] = new Fraction(v, BigInteger.ONE);
                v = v.multiply(xs[i]);
            }
            mat[i][k] = new Fraction(ys[i], BigInteger.ONE);
        }

        for (int col = 0; col < k; col++) {
            int pivot = col;
            for (int r = col; r < k; r++) {
                if (!mat[r][col].num.equals(BigInteger.ZERO)) {
                    pivot = r;
                    break;
                }
            }
            if (pivot != col) {
                Fraction[] tmp = mat[pivot];
                mat[pivot] = mat[col];
                mat[col] = tmp;
            }
            Fraction pivotVal = mat[col][col];
            for (int c = col; c <= k; c++)
                mat[col][c] = mat[col][c].div(pivotVal);
            for (int r = 0; r < k; r++) {
                if (r == col) continue;
                Fraction factor = mat[r][col];
                for (int c = col; c <= k; c++) {
                    mat[r][c] = mat[r][c].sub(factor.mul(mat[col][c]));
                }
            }
        }

        Fraction[] coef = new Fraction[k];
        for (int i = 0; i < k; i++) coef[i] = mat[i][k];
        return coef;
    }

    static BigInteger parseBase(String val, int base) {
        return new BigInteger(val, base);
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.err.println("Usage: java PolynomialSolver <input.json>");
            return;
        }

        String jsonContent = new String(Files.readAllBytes(Paths.get(args[0])));

        // Extract k
        Matcher mKeys = Pattern.compile("\"k\"\\s*:\\s*(\\d+)").matcher(jsonContent);
        int k = 0;
        if (mKeys.find()) {
            k = Integer.parseInt(mKeys.group(1));
        }

        List<BigInteger> xs = new ArrayList<>();
        List<BigInteger> ys = new ArrayList<>();

        // Match each data block:  "number": { "base": "...", "value": "..." }
        Pattern p = Pattern.compile("\"(\\d+)\"\\s*:\\s*\\{\\s*\"base\"\\s*:\\s*\"?(\\d+)\"?\\s*,\\s*\"value\"\\s*:\\s*\"(\\w+)\"");
        Matcher m = p.matcher(jsonContent);
        while (m.find()) {
            BigInteger x = new BigInteger(m.group(1));
            int base = Integer.parseInt(m.group(2));
            String value = m.group(3);
            BigInteger y = parseBase(value, base);
            xs.add(x);
            ys.add(y);
        }

        if (xs.size() < k) {
            System.err.println("Not enough points to solve polynomial");
            return;
        }

        BigInteger[] xArr = new BigInteger[k];
        BigInteger[] yArr = new BigInteger[k];
        for (int i = 0; i < k; i++) {
            xArr[i] = xs.get(i);
            yArr[i] = ys.get(i);
        }

        Fraction[] coef = solveVandermonde(xArr, yArr, k);

        // Output only constant term "c" in JSON format
        System.out.println("{\"c\": \"" + coef[0].toString() + "\"}");
    }
}
