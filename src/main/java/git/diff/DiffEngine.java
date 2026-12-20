package git.diff;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Line-by-line diff engine using Longest Common Subsequence (LCS) to produce unified diffs.
 */
public final class DiffEngine {

    private DiffEngine() {}

    public static String unifiedDiff(String pathA, String pathB, String textA, String textB) {
        List<String> a = textA.isEmpty() ? List.of() : Arrays.asList(textA.split("\n", -1));
        List<String> b = textB.isEmpty() ? List.of() : Arrays.asList(textB.split("\n", -1));

        int n = a.size();
        int m = b.size();
        int[][] dp = new int[n + 1][m + 1];
        for (int i = n - 1; i >= 0; i--) {
            for (int j = m - 1; j >= 0; j--) {
                if (a.get(i).equals(b.get(j))) {
                    dp[i][j] = 1 + dp[i + 1][j + 1];
                } else {
                    dp[i][j] = Math.max(dp[i + 1][j], dp[i][j + 1]);
                }
            }
        }

        List<String> hunks = new ArrayList<>();
        int i = 0, j = 0;
        while (i < n || j < m) {
            if (i < n && j < m && a.get(i).equals(b.get(j))) {
                hunks.add(" " + a.get(i));
                i++;
                j++;
            } else if (j < m && (i == n || dp[i][j + 1] >= dp[i + 1][j])) {
                hunks.add("+" + b.get(j));
                j++;
            } else if (i < n) {
                hunks.add("-" + a.get(i));
                i++;
            }
        }

        boolean hasChanges = hunks.stream().anyMatch(l -> l.startsWith("+") || l.startsWith("-"));
        if (!hasChanges) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("--- a/").append(pathA).append('\n');
        sb.append("+++ b/").append(pathB).append('\n');
        sb.append("@@ -1,").append(n).append(" +1,").append(m).append(" @@\n");
        for (String line : hunks) {
            sb.append(line).append('\n');
        }
        return sb.toString();
    }
}
