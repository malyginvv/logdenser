package pro.malygin.logdenser.transformer;

import java.util.EnumMap;
import java.util.List;
import java.util.function.UnaryOperator;

public class Transformers {
    // masking expressions are the "regex" lists from Loghub-2.0 benchmark settings (benchmark/old_benchmark/*_benchmark.py)
    private static final EnumMap<Dataset, UnaryOperator<String>> TRANSFORMERS = new EnumMap<>(Dataset.class) {{
        put(Dataset.APACHE, new CompositeTransformer(List.of(
                new ApacheLogTransformer(),
                new MaskingTransformer("(\\d+\\.){3}\\d+")
        )));
    }};

    public static UnaryOperator<String> transformer(Dataset dataset) {
        return TRANSFORMERS.get(dataset);
    }

    public static int minimumOperations(int[] nums) {
        int min = 1000000;
        for (int n : nums) min = Math.min(min, n);

        for (int i = 0; i < nums.length; i++) {
            if (nums[i] == min) nums[i] = 0;
        }

        int start = -1;
        for (int i = 0; i < nums.length; i++) {
            if (nums[i] != 0) {
                start = i;
                break;
            }
        }

        if (start == -1) return 1;

        int result = 1;
        for (int i = start + 1; i < nums.length; i++) {
            if (nums[start] == 0) {
                start = i;
                continue;
            }
            if (nums[i] != nums[start]) {
                result++;
                start = i;
            }
        }
        return result;
    }

    public static int minimumOperations2(int[] nums) {
        int n = nums.length;
        int result = 0;

        boolean zeroed = false;
        while (!zeroed) {
            zeroed = true;
            int i = 0;
            while (i < n) {
                while (i < n && nums[i] == 0) i++;
                if (i >= n) break;
                zeroed = false;

                int minVal = 1000000;
                int j = i;
                while (j < n && nums[j] > 0) {
                    minVal = Math.min(minVal, nums[j]);
                    j++;
                }

                for (int k = i; k < j; k++) {
                    if (nums[k] == minVal) {
                        nums[k] = 0;
                    }
                }

                result++;
                i = j;
            }
        }

        return result;
    }

    public static int minimumOperations1(int[] nums) {
        int operations = 0;
        int n = nums.length;

        int i = 0;
        while (i < n) {
            if (nums[i] == 0) {
                i++;
            } else {
                operations++;
                while (i < n && nums[i] != 0) {
                    i++;
                }
            }
        }

        return operations;
    }

    public static void main(String[] args) {
        System.out.println(minimumOperations2(new int[] {3,1,2,1}));
        System.out.println(minimumOperations2(new int[] {1,2,1,2,1,2}));
    }
}
