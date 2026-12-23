package corex.simulation;

import java.math.BigInteger;

public final class NumberConversion {
    private NumberConversion() {}
    public record Conversion(BigInteger value, String binary, String octal, String decimal, String hexadecimal, String steps) {}
    public static Conversion convert(String input,int radix) {
        if (radix != 2 && radix != 8 && radix != 10 && radix != 16) throw new IllegalArgumentException("Select a supported radix.");
        String digits = input.trim().replace("_","");
        if (digits.length() > 128 || digits.isEmpty()) throw new IllegalArgumentException("Enter up to 128 digits.");
        BigInteger value = new BigInteger(digits,radix);
        String absolute = digits.startsWith("-") || digits.startsWith("+") ? digits.substring(1) : digits;
        StringBuilder steps = new StringBuilder("Positional expansion (base ").append(radix).append(")\n");
        BigInteger sum = BigInteger.ZERO;
        for (int i=0;i<absolute.length();i++) {
            int digit = Character.digit(absolute.charAt(i),radix);
            int exponent = absolute.length()-1-i;
            BigInteger term = BigInteger.valueOf(radix).pow(exponent).multiply(BigInteger.valueOf(digit));
            sum = sum.add(term);
            steps.append(digit).append(" × ").append(radix).append("^").append(exponent).append(" = ").append(term).append("\n");
        }
        steps.append("Sum = ").append(sum).append(value.signum()<0 ? "; apply negative sign." : "");
        for(int target:new int[]{2,8,16}){
            steps.append("\n\nRepeated division by ").append(target).append("\n");
            BigInteger current = value.abs();
            do {
                BigInteger[] qr = current.divideAndRemainder(BigInteger.valueOf(target));
                steps.append(current).append(" ÷ ").append(target).append(" = ").append(qr[0]).append(" remainder ").append(qr[1].toString(target).toUpperCase()).append("\n");
                current=qr[0];
            } while(current.signum()!=0);
            steps.append("Read remainders from bottom to top: ").append(value.toString(target).toUpperCase());
        }
        return new Conversion(value,value.toString(2),value.toString(8),value.toString(),value.toString(16).toUpperCase(),steps.toString());
    }
}
