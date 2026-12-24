package dev.rev.denji;

import java.util.HashMap;
import java.util.Map;

/** Written by tools/combat_animations.py: which blow falls at which tick, "tick kind" in order; a minus is the mirrored one. */
final class Blows {
   private static final Map<String, String> ALL = new HashMap<>();

   private Blows() {}

   static String of(int form, String move, int tick) {
      String s = ALL.get(form + "." + move);
      if (s == null) return null;
      for (String w : s.split(" ")) {
         int i = 0;
         while (Character.isDigit(w.charAt(i))) i++;
         if (Integer.parseInt(w.substring(0, i)) == tick) return w.substring(i);
      }
      return null;
   }

   private static void form(int n, String... kv) { for (int i = 0; i < kv.length; i += 2) ALL.put(n + "." + kv[i], kv[i + 1]); }

   static {
      form(2, "slash1", "4R", "slash2", "4-R", "slash3", "7X", "slash4", "5HB", "slash5", "9KB", "counter", "7XO", "smash", "13DD", "hook", "5T 13L", "cyclone", "4SS 12XO 20SS", "dive", "10KU 15DD", "rip", "4P 8-P 12P 16-P 20X 24RIP");
      form(3, "slash1", "4X", "slash2", "4CL", "slash3", "7SS", "slash4", "5RIP", "slash5", "4R 9DD", "counter", "7SS", "smash", "13DD", "hook", "5T 13L", "cyclone", "4SS 12SS 20SS", "dive", "10KU 15DD", "rip", "4CL 8-CL 12CL 16-CL 20X 24RIP");
      form(11, "slash1", "4-P", "slash2", "4KF", "slash3", "7KR", "slash4", "5KN", "slash5", "9KB", "counter", "7KU", "smash", "13KA", "lunge", "6KJ", "flurry", "4-P 8P 12KF 16-P 20KS", "wave", "8KS", "cross", "8P 11-P", "signature", "6UP 12KS", "ultimate", "23KA", "burst", "12O");
      form(12, "slash1", "4R", "slash2", "4L", "slash3", "7O", "slash4", "5U", "slash5", "9SP", "counter", "7B", "smash", "13O", "lunge", "6B", "flurry", "4R 8L 12H 16UL 20O", "wave", "8R", "cross", "8H 11UL", "ultimate", "23O");
      form(13, "slash1", "4R", "slash2", "4KS", "slash3", "7SP", "slash4", "5U", "slash5", "9SO", "counter", "7H", "smash", "13O", "lunge", "6T", "flurry", "4R 8L 12H 16UL 20O", "wave", "8U", "cross", "8H 11UL", "signature", "12O", "ultimate", "23O");
      form(14, "slash1", "4H", "slash2", "4UL", "slash3", "7SP", "slash4", "5T", "slash5", "4R 9SP", "counter", "7SP", "smash", "13SO", "lunge", "6T", "flurry", "4H 8SP 12UL 16R 20T", "wave", "8H", "cross", "8H 11UL", "signature", "10H", "ultimate", "23O", "burst", "12O");
      form(15, "slash1", "4U", "slash2", "4CL", "slash3", "7SP", "slash4", "5H", "slash5", "5L 9O", "counter", "7CL", "smash", "13SO", "lunge", "6T", "flurry", "4R 8CL 12U 16SP 20O", "wave", "8H", "cross", "8H 11UL", "ultimate", "23O");
      form(16, "slash1", "4FL", "slash2", "4CL", "slash3", "7O", "slash4", "5KF", "slash5", "9H", "counter", "7PM", "smash", "13KA", "lunge", "6T", "flurry", "4CL 8FL 12-CL 16H 20O", "wave", "8L", "cross", "8H 11UL", "ultimate", "23O");
      form(17, "slash1", "4FL", "slash2", "4H", "slash3", "7U", "slash4", "5PM", "slash5", "9O", "counter", "7PM", "smash", "13O", "lunge", "6PM", "flurry", "4FL 8H 12L 16U 20O", "wave", "8H", "cross", "8H 11UL", "signature", "14O", "ultimate", "23O");
      form(18, "slash1", "4H", "slash2", "4L", "slash3", "7O", "slash4", "5UL", "slash5", "9SP", "counter", "7PM", "smash", "13O", "lunge", "6T", "flurry", "4FL 8H 12L 16U 20O", "wave", "8R", "cross", "8H 11UL", "signature", "15O");
      form(19, "slash1", "4KS", "slash2", "4R", "slash3", "7KB", "slash4", "5KU", "slash5", "4L 9KA", "counter", "7P", "smash", "13KA", "lunge", "6KJ", "flurry", "4KF 8H 12KS 16L 20KR", "wave", "8H", "cross", "8H 11UL", "ultimate", "23O");
      form(20, "slash1", "4H", "slash2", "4P", "slash3", "7U", "slash4", "5SP", "slash5", "9O", "counter", "7PM", "smash", "13O", "lunge", "6SH", "flurry", "4H 8L 12KF 16U 20O", "wave", "8R", "cross", "8H 11UL", "ultimate", "23O", "burst", "12O");
      form(21, "slash1", "4R", "slash2", "4-T", "slash3", "7X", "slash4", "5-U", "slash5", "9SS", "counter", "7XO", "smash", "13DD", "lunge", "6TT", "flurry", "4R 8-R 12XO 16SS 20X", "wave", "8-T", "cross", "8XO 11X", "signature", "6H 11-H 17X", "ultimate", "23O", "burst", "12O");
      form(22, "slash1", "4O", "slash2", "4-H", "slash3", "7DD", "slash4", "5XO", "slash5", "5R 9SS", "counter", "7-PM", "smash", "13DD", "lunge", "6TT", "flurry", "4H 8-H 12X 16XO 20DD", "wave", "8R", "cross", "8XO 11X", "ultimate", "23O");
      form(23, "slash1", "4R", "slash2", "4H", "slash3", "7O", "slash4", "5UL", "slash5", "9SP", "counter", "7B", "smash", "13O", "lunge", "6T", "flurry", "4R 8L 12U 16H 20O", "wave", "8R", "cross", "8R 11UL", "signature", "14O", "burst", "12O");
      form(24, "slash1", "4H", "slash2", "4CL", "slash3", "7O", "slash4", "5U", "slash5", "5L 9SP", "counter", "7PM", "smash", "13SO", "lunge", "6T", "flurry", "4H 8CL 12U 16SP 20O", "wave", "8R", "cross", "8H 11UL");
      form(31, "slash1", "4T", "slash2", "4L", "slash3", "7SP", "slash4", "5U", "slash5", "5H 9T", "counter", "7UL", "smash", "13O", "lunge", "6T", "flurry", "4T 8H 12T 16L 20T", "cross", "8R 13UL", "ultimate", "26O");
      form(41, "slash1", "4FL", "slash2", "4H", "slash3", "7R", "slash4", "5U", "slash5", "9L", "counter", "7PM", "smash", "13O", "lunge", "6T", "flurry", "4FL 8H 12L 16U 20R", "cross", "9FL 13R", "wave", "9H", "grip", "8PM");
      form(42, "slash1", "4H", "slash2", "4T", "slash3", "7U", "slash4", "5KF", "slash5", "9SP", "counter", "7PM", "smash", "13O", "lunge", "6T", "flurry", "4T 8T 12H 16L 20T", "cross", "9KS 13R", "ultimate", "18H 26T", "wave", "9UL", "grip", "8PM", "signature", "14T");
      form(43, "slash1", "4PM", "slash2", "4FL", "slash3", "7H", "slash4", "5CL", "slash5", "9O", "counter", "7PM", "smash", "13O", "lunge", "6T", "flurry", "4FL 8H 12L 16U 20R", "cross", "9FL 13PM", "grip", "8PM");
      form(44, "slash1", "4R", "slash2", "4L", "slash3", "7T", "slash4", "5KS", "slash5", "9U", "counter", "7PM", "smash", "13O", "lunge", "6T", "flurry", "4FL 8H 12L 16U 20R", "cross", "9R 13L", "ultimate", "18H 26T", "wave", "9T", "grip", "8PM");
      form(45, "slash1", "4H", "slash2", "4L", "slash3", "7SP", "slash4", "5T", "slash5", "5H 9SP", "counter", "7PM", "smash", "13O", "lunge", "6T", "flurry", "4H 8L 12SP 16H 20SP", "cross", "9H 13SP", "ultimate", "12H 19L 26SP", "wave", "9U", "grip", "8PM");
      form(46, "slash1", "4PM", "slash2", "4CL", "slash3", "7-PM", "slash4", "5-CL", "slash5", "9O", "counter", "7PM", "smash", "13O", "lunge", "6PM", "flurry", "4PM 8-PM 12CL 16-CL 20PM", "cross", "9CL 13-CL", "grip", "8PM");
      form(47, "slash1", "4H", "slash2", "4CL", "slash3", "7U", "slash4", "5L", "slash5", "9SP", "counter", "7PM", "smash", "13SO", "lunge", "6T", "flurry", "4FL 8H 12L 16U 20R", "cross", "9H 13SP", "wave", "9R", "grip", "8CL");
      form(48, "slash1", "4CL", "slash2", "4-CL", "slash3", "7X", "slash4", "5HB", "slash5", "9DD", "counter", "7RIP", "smash", "13DD", "lunge", "6TT", "flurry", "4CL 8-CL 12CL 16-CL 20RIP", "cross", "9X 13RIP", "grip", "8X");
      form(49, "slash1", "4FL", "slash2", "4-PM", "slash3", "7H", "slash4", "5KF", "slash5", "9O", "counter", "7-PM", "smash", "13KA", "lunge", "6-PM", "flurry", "4FL 8H 12L 16FL 20O", "cross", "9FL 13O", "grip", "8-PM");
   }
}
