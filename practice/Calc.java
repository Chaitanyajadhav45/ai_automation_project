public class Calc {
    static int add(int a, int b) {
        return a + b;
    }

    public static void main(String[] args) {
        int result = add(2, 3);
        if (result != 5) {
            throw new AssertionError("add(2, 3) should be 5 but was " + result);
        }
        System.out.println("Calc works");
    }
}
