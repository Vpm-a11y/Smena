package ua.smena;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class Tabs {
  static int tab = 0, month = 0, period = 1;
  static long sel = -1;
  static final String[] TYPES = {"G", "B", "T", "E", "O"}, NAMES = {"Glovo", "Bolt", "Чайові", "Витрата", "Перенесено"};

  static boolean draw(Main m) {
    LinearLayout r = row(m, m.root);
    String[] names = {"Головна", "Календар", "Статистика"};
    for (int i = 0; i < 3; i++) {
      final int n = i;
      chip(m, r, names[i], tab == i, () -> { tab = n; m.show(); });
    }
    if (tab == 1) calendar(m);
    if (tab == 2) stats(m);
    return tab != 0;
  }

  static LinearLayout row(Main m, LinearLayout parent) {
    LinearLayout r = new LinearLayout(m); parent.addView(r); return r;
  }

  static void chip(Main m, LinearLayout r, String s, boolean on, Runnable a) {
    TextView t = Ui.text(m, s, 13, Color.WHITE); t.setGravity(Gravity.CENTER);
    int c = on ? 0xFF3D5AFE : 0xFF1A2238;
    t.setBackground(Ui.shape(m, c, c));
    if (a != null) t.setOnClickListener(v -> a.run());
    LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, Ui.dp(m, 46), 1);
    q.setMargins(3, 3, 3, 3); r.addView(t, q);
  }

  static String date(long day, String format) {
    SimpleDateFormat f = new SimpleDateFormat(format, new Locale("uk"));
    f.setTimeZone(TimeZone.getTimeZone("UTC"));
    return f.format(new Date(day * 86400000L));
  }

  static Map<Long, Float> totals(Main m) {
    Map<Long, Float> map = new TreeMap<>();
    for (String s : m.d.lines()) {
      String[] a = s.split(";");
      map.merge(Long.parseLong(a[0]), Float.parseFloat(a[3]), Float::sum);
    }
    return map;
  }

  static void calendar(Main m) {
    long today = Data.today();
    if (sel < 0) sel = today;
    Calendar c = new GregorianCalendar(TimeZone.getTimeZone("UTC"));
    c.setTimeInMillis(today * 86400000L);
    c.set(Calendar.DAY_OF_MONTH, 1);
    c.add(Calendar.MONTH, month);
    long first = c.getTimeInMillis() / 86400000L;
    int len = c.getActualMaximum(Calendar.DAY_OF_MONTH), skip = (c.get(Calendar.DAY_OF_WEEK) + 5) % 7;
    Map<Long, Float> map = totals(m);

    LinearLayout head = row(m, m.root);
    chip(m, head, "‹", false, () -> { month--; m.show(); });
    chip(m, head, date(first, "LLLL yyyy"), false, null);
    chip(m, head, "›", false, () -> { month++; m.show(); });
    LinearLayout grid = null;
    for (int cell = 0; cell < (skip + len + 6) / 7 * 7; cell++) {
      if (cell % 7 == 0) grid = row(m, m.root);
      int i = cell - skip;
      if (i < 0 || i >= len) {
        grid.addView(new View(m), new LinearLayout.LayoutParams(0, 1, 1));
        continue;
      }
      final long k = first + i;
      String label = (i + 1) + (map.containsKey(k) ? "\n" + Math.round(map.get(k)) : "");
      chip(m, grid, label, k == sel, () -> { sel = k; m.show(); });
    }

    LinearLayout card = m.card(0xFF1A2238, 0xFF151B2E);
    m.line(card, date(sel, "d MMMM, EEEE"), 16, 0xFFFFD35C);
    m.line(card, Math.round(map.getOrDefault(sel, 0f)) + " ₴", 32, Color.WHITE);
    for (String s : m.d.lines()) {
      String[] a = s.split(";");
      if (Long.parseLong(a[0]) != sel) continue;
      int n = Arrays.asList(TYPES).indexOf(a[1]);
      m.line(card, (n < 0 ? a[1] : NAMES[n]) + ":  " + Math.round(Float.parseFloat(a[3])) + " ₴", 15, 0xFFB8C2DA);
    }
  }

  static void stats(Main m) {
    long today = Data.today();
    String[] names = {"7 днів", "30 днів", "Місяць", "Все"};
    LinearLayout r = row(m, m.root);
    for (int i = 0; i < 4; i++) {
      final int n = i;
      chip(m, r, names[i], period == i, () -> { period = n; m.show(); });
    }
    long monthStart = today - Integer.parseInt(date(today, "d")) + 1;
    long from = period == 0 ? today - 6 : period == 1 ? today - 29 : period == 2 ? monthStart : 0;

    float income = 0, spent = 0, orders = 0, all = 0;
    int count = 0;
    float[] by = new float[5];
    Map<Long, Float> days = new TreeMap<>();
    for (String s : m.d.lines()) {
      String[] a = s.split(";");
      long day = Long.parseLong(a[0]);
      float v = Float.parseFloat(a[3]);
      all += v;
      if (day < from || day > today) continue;
      days.merge(day, v, Float::sum);
      int n = Arrays.asList(TYPES).indexOf(a[1]);
      if (n >= 0) by[n] += v;
      if (a[1].equals("E")) spent -= v; else income += v;
      if (a[1].equals("G") || a[1].equals("B")) { orders += v; count++; }
    }

    float net = income - spent;
    int hit = 0;
    long best = -1;
    float[] week = new float[7];
    int[] worked = new int[7];
    for (Map.Entry<Long, Float> e : days.entrySet()) {
      if (e.getValue() >= m.d.goal()) hit++;
      if (best < 0 || e.getValue() > days.get(best)) best = e.getKey();
      int w = (int) ((e.getKey() + 3) % 7);
      week[w] += e.getValue(); worked[w]++;
    }

    LinearLayout a = m.card(0xFF3D5AFE, 0xFF7B2FF7);
    m.line(a, "ЧИСТИМИ", 14, 0xCCFFFFFF);
    m.line(a, Math.round(net) + " ₴", 36, Color.WHITE);
    m.line(a, "Дохід " + Math.round(income) + " ₴   Витрати " + Math.round(spent) + " ₴", 14, Color.WHITE);

    float avg = days.isEmpty() ? 0 : net / days.size();
    LinearLayout b = m.card(0xFF1A2238, 0xFF151B2E);
    m.line(b, "Робочих днів: " + days.size(), 15, Color.WHITE);
    m.line(b, "В середньому за день: " + Math.round(avg) + " ₴", 15, Color.WHITE);
    m.line(b, "Ціль дня виконана: " + hit + " з " + days.size(), 15, Color.WHITE);
    if (count > 0) m.line(b, "Середній запис Glovo/Bolt: " + Math.round(orders / count) + " ₴", 15, Color.WHITE);
    if (best >= 0) m.line(b, "Найкращий день: " + date(best, "d.MM") + ", " + Math.round(days.get(best)) + " ₴", 15, Color.WHITE);
    int top = -1;
    for (int i = 0; i < 7; i++)
      if (worked[i] > 0 && (top < 0 || week[i] / worked[i] > week[top] / worked[top])) top = i;
    String[] wd = {"понеділок", "вівторок", "середа", "четвер", "п’ятниця", "субота", "неділя"};
    if (top >= 0) m.line(b, "Найвигідніший: " + wd[top] + ", ~" + Math.round(week[top] / worked[top]) + " ₴", 15, Color.WHITE);
    float left = m.d.num("tgoal", 30000) - all;
    if (avg > 0 && left > 0) m.line(b, "До цілі накопичення ще ~" + (int) Math.ceil(left / avg) + " роб. днів", 15, 0xFFFFD35C);

    LinearLayout src = m.card(0xFF1A2238, 0xFF151B2E);
    m.line(src, "Звідки гроші", 16, 0xFFFFD35C);
    for (int i = 0; i < 3; i++)
      m.line(src, NAMES[i] + ": " + Math.round(by[i]) + " ₴ (" + (income > 0 ? Math.round(by[i] * 100 / income) : 0) + "%)", 15, Color.WHITE);

    int size = period == 0 ? 7 : 30;
    float[] values = new float[size];
    Map<Long, Float> map = totals(m);
    for (int i = 0; i < size; i++) values[i] = map.getOrDefault(today - size + 1 + i, 0f);
    LinearLayout g = m.card(0xFF1A2238, 0xFF151B2E);
    m.line(g, "Чистими по днях (" + size + "). Лінія: ціль", 14, 0xFFFFD35C);
    g.addView(new Chart(m, values, m.d.goal()), new LinearLayout.LayoutParams(-1, Ui.dp(m, 160)));
  }

  static class Chart extends View {
    final float[] v; final int goal;
    Chart(Main m, float[] v, int goal) { super(m); this.v = v; this.goal = goal; }
    protected void onDraw(Canvas c) {
      Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
      float max = goal, w = (float) getWidth() / v.length, h = getHeight() - 4;
      for (float x : v) max = Math.max(max, x);
      for (int i = 0; i < v.length; i++) {
        p.setColor(v[i] >= goal ? 0xFF35D07F : 0xFF5A7BFF);
        c.drawRect(i * w + 2, h - Math.max(0, v[i]) / max * (h - 4), (i + 1) * w - 2, h, p);
      }
      p.setColor(0xFFFFD35C); p.setStrokeWidth(3);
      float y = h - goal / max * (h - 4);
      c.drawLine(0, y, getWidth(), y, p);
    }
  }
}
