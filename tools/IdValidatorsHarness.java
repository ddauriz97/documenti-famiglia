import io.github.ddauriz97.documenti.ids.IdValidators;
import java.io.*;
import java.util.*;
public class Harness {
  public static void main(String[] a) throws Exception {
    BufferedReader r = new BufferedReader(new InputStreamReader(System.in));
    Map<String,int[]> stats = new TreeMap<>();
    Map<String,List<String>> fn = new TreeMap<>();
    String line;
    while ((line = r.readLine()) != null) {
      String[] p = line.split("\t");
      boolean ref = p[2].equals("1");
      boolean mine = IdValidators.check(p[0], p[1]) == IdValidators.VALID;
      int[] s = stats.computeIfAbsent(p[0], k -> new int[4]);
      s[0]++; if (ref) s[1]++;
      if (ref && !mine) { s[2]++; fn.computeIfAbsent(p[0], k->new ArrayList<>()).add(p[1]); }
      if (!ref && mine) s[3]++;
    }
    for (var e : stats.entrySet()) {
      int[] s = e.getValue();
      System.out.printf("%-12s samples=%d refValid=%d FALSE_NEG=%d falsePos=%d %s%n", e.getKey(), s[0], s[1], s[2], s[3],
        fn.containsKey(e.getKey()) ? fn.get(e.getKey()).subList(0, Math.min(3, fn.get(e.getKey()).size())) : "");
    }
  }
}
