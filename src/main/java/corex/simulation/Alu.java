package corex.simulation;

import java.math.BigInteger;

/** Fixed-width bit-vector operations. Flag semantics are stated in the supplemental lab. */
public final class Alu {
    public enum Operation { ADD, SUBTRACT, MULTIPLY, DIVIDE, AND, OR, XOR, NOT, SHIFT_LEFT, LOGICAL_RIGHT, ARITHMETIC_RIGHT, ROTATE_RIGHT }
    public record Result(String a,String b,String bits,long unsigned,long signed,boolean carry,boolean zero,
                         boolean negative,boolean overflow,String trace) {}
    private Alu(){}
    public static Result compute(Operation operation,int width,long a,long b,boolean signed) {
        if(width<2||width>32)throw new IllegalArgumentException("Select a width from 2 to 32 bits.");
        long modulus=1L<<width, mask=modulus-1, sign=modulus/2;
        long min=signed?-sign:0,max=signed?sign-1:mask;
        boolean shift=operation==Operation.SHIFT_LEFT||operation==Operation.LOGICAL_RIGHT||operation==Operation.ARITHMETIC_RIGHT||operation==Operation.ROTATE_RIGHT;
        if(a<min||a>max||(!shift&&operation!=Operation.NOT&&(b<min||b>max)))throw new IllegalArgumentException("Operand is outside the selected representation's range.");
        if(shift&&(b<0||b>=width))throw new IllegalArgumentException("Shift distance must be 0–width−1.");
        long x=a&mask,y=b&mask,raw=0;
        boolean carry=false,overflow=false;
        long sx=sign(x,modulus),sy=sign(y,modulus);
        StringBuilder trace=new StringBuilder();
        switch(operation){
            case ADD -> {
                raw=x+y;carry=raw>mask;overflow=sx+sy < -sign||sx+sy>=sign;
                int c=0;
                for(int i=0;i<width;i++){
                    int ai=(int)((x>>i)&1),bi=(int)((y>>i)&1),s=ai+bi+c;
                    trace.append("Bit ").append(i).append(": ").append(ai).append(" + ").append(bi).append(" + carry ").append(c).append(" → ").append(s&1).append(", carry ").append(s>>1).append("\n");
                    c=s>>1;
                }
            }
            case SUBTRACT -> {
                raw=x-y;carry=x>=y;overflow=sx-sy < -sign||sx-sy>=sign;
                trace.append("A + two's complement(B)\n").append(bits(x,width)).append(" + ").append(bits((-y)&mask,width)).append("\n");
            }
            case MULTIPLY -> {
                BigInteger product=BigInteger.valueOf(x).multiply(BigInteger.valueOf(y));
                raw=product.longValue();carry=product.bitLength()>width;
                BigInteger sp=BigInteger.valueOf(sx).multiply(BigInteger.valueOf(sy));
                overflow=sp.compareTo(BigInteger.valueOf(-sign))<0||sp.compareTo(BigInteger.valueOf(sign-1))>0;
                for(int i=0;i<width;i++) if(((y>>i)&1)!=0)trace.append("Partial product bit ").append(i).append(": ").append(BigInteger.valueOf(x).shiftLeft(i).toString(2)).append("\n");
                trace.append("Keep the low ").append(width).append(" bits.");
            }
            case DIVIDE -> {
                if(y==0)throw new IllegalArgumentException("Division by zero.");
                raw=signed?sx/sy:x/y;overflow=signed&&sx==-sign&&sy==-1;
                trace.append("Integer quotient ").append(raw).append(", remainder ").append(signed?sx%sy:x%y).append("\nTruncate toward zero for signed division.");
            }
            case AND -> raw=x&y;
            case OR -> raw=x|y;
            case XOR -> raw=x^y;
            case NOT -> raw=~x;
            case SHIFT_LEFT -> {raw=x<<b;carry=b>0&&((x>>(width-b))&1)!=0;}
            case LOGICAL_RIGHT -> {raw=x>>>b;carry=b>0&&((x>>(b-1))&1)!=0;}
            case ARITHMETIC_RIGHT -> {raw=sx>>b;carry=b>0&&((x>>(b-1))&1)!=0;}
            case ROTATE_RIGHT -> {raw=(x>>>b)|(x<<(width-b));carry=b>0&&((x>>(b-1))&1)!=0;}
        }
        long result=raw&mask;
        if(trace.length()==0){
            if(shift)trace.append("Move bits ").append(b).append(" position(s); ").append(operation==Operation.ARITHMETIC_RIGHT?"replicate the sign bit.":operation==Operation.ROTATE_RIGHT?"wrap displaced bits.":"fill vacant positions with zero.");
            else for(int i=width-1;i>=0;i--)trace.append("Bit ").append(i).append(": ").append((x>>i)&1).append(" ").append(operation).append(" ").append(operation==Operation.NOT?"":(y>>i)&1).append(" → ").append((result>>i)&1).append("\n");
        }
        return new Result(bits(x,width),bits(y,width),bits(result,width),result,sign(result,modulus),carry,result==0,(result&sign)!=0,overflow,trace.toString());
    }
    private static long sign(long x,long modulus){return x>=modulus/2?x-modulus:x;}
    public static String bits(long value,int width){String s=Long.toBinaryString(value&((1L<<width)-1));return "0".repeat(width-s.length())+s;}
}
