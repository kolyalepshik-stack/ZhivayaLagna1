package ru.zhivayalagna.app;

import android.app.Activity;
import android.content.*;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.Locale;

public class MainActivity extends Activity {
    private TextView headline, details, next, runningText;
    private EditText latInput, lonInput;
    private final Handler handler = new Handler();
    private final Runnable ticker = new Runnable() { @Override public void run() { refresh(); handler.postDelayed(this, 1000); } };
    private SharedPreferences prefs;
    @Override public void onCreate(Bundle b) {
        super.onCreate(b); prefs = getSharedPreferences("prefs", MODE_PRIVATE);
        buildUi(); refresh();
        if (prefs.getBoolean("running", false)) startServiceCompat();
    }
    @Override protected void onResume() { super.onResume(); handler.post(ticker); }
    @Override protected void onPause() { handler.removeCallbacks(ticker); super.onPause(); }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(26, 34, 26, 30); root.setGravity(Gravity.CENTER_HORIZONTAL); root.setBackgroundColor(0xFF101A2B); scroll.addView(root);
        TextView title = text("✦  ЖИВАЯ ЛАГНА  ✦", 27, 0xFFFFD780); root.addView(title);
        TextView subtitle = text("Астрологический наблюдатель", 14, 0xFFB7C7DA); root.addView(subtitle);
        headline = text("Расчёт положения…", 25, 0xFFFFFFFF); root.addView(headline);
        details = text("", 17, 0xFFE1E9F2); root.addView(details);
        runningText = text("", 15, 0xFF91D6B2); root.addView(runningText);
        next = text("", 15, 0xFFFFD780); root.addView(next);
        LinearLayout buttons = new LinearLayout(this); buttons.setOrientation(LinearLayout.HORIZONTAL); buttons.setGravity(Gravity.CENTER);
        Button start = new Button(this); start.setText("▶ СТАРТ"); start.setOnClickListener(v -> startWatch()); buttons.addView(start, new LinearLayout.LayoutParams(0, -2, 1));
        Button stop = new Button(this); stop.setText("■ СТОП"); stop.setOnClickListener(v -> stopWatch()); buttons.addView(stop, new LinearLayout.LayoutParams(0, -2, 1)); root.addView(buttons);
        root.addView(text("МЕСТО РАСЧЁТА", 16, 0xFFFFD780));
        latInput = new EditText(this); latInput.setSingleLine(true); latInput.setTextColor(0xFFFFFFFF); latInput.setHintTextColor(0xFF9BAABD); latInput.setHint("Широта, например 55.7558"); latInput.setInputType(8194); root.addView(latInput, new LinearLayout.LayoutParams(-1, -2));
        lonInput = new EditText(this); lonInput.setSingleLine(true); lonInput.setTextColor(0xFFFFFFFF); lonInput.setHintTextColor(0xFF9BAABD); lonInput.setHint("Долгота, например 37.6173"); lonInput.setInputType(8194); root.addView(lonInput, new LinearLayout.LayoutParams(-1, -2));
        Button save = new Button(this); save.setText("СОХРАНИТЬ КООРДИНАТЫ"); save.setOnClickListener(v -> saveLocation()); root.addView(save);
        TextView note = text("Сидерический зодиак • Лахири\nРаботает офлайн. По умолчанию — Москва.\nДля Meizu/Flyme разреши автозапуск и работу в фоне.", 13, 0xFF9BAABD); root.addView(note);
        double lat = getLat(), lon = getLon(); latInput.setText(String.format(Locale.US, "%.4f", lat)); lonInput.setText(String.format(Locale.US, "%.4f", lon));
        setContentView(scroll);
    }
    private TextView text(String s, int size, int color) { TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); t.setGravity(Gravity.CENTER); t.setPadding(0, 12, 0, 12); return t; }
    private double getLat() { return Double.longBitsToDouble(prefs.getLong("lat", Double.doubleToLongBits(55.7558))); }
    private double getLon() { return Double.longBitsToDouble(prefs.getLong("lon", Double.doubleToLongBits(37.6173))); }
    private void saveLocation() {
        try { double lat = Double.parseDouble(latInput.getText().toString().trim().replace(',', '.')); double lon = Double.parseDouble(lonInput.getText().toString().trim().replace(',', '.'));
            if (lat < -90 || lat > 90 || lon < -180 || lon > 180) throw new NumberFormatException();
            prefs.edit().putLong("lat", Double.doubleToLongBits(lat)).putLong("lon", Double.doubleToLongBits(lon)).apply();
            if (prefs.getBoolean("running", false)) startServiceCompat(); refresh(); Toast.makeText(this, "Координаты сохранены", Toast.LENGTH_SHORT).show();
        } catch (Exception e) { Toast.makeText(this, "Проверь широту и долготу", Toast.LENGTH_LONG).show(); }
    }
    private void startWatch() {
        AstroCalc.Position p = AstroCalc.position(System.currentTimeMillis(), getLat(), getLon());
        prefs.edit().putBoolean("running", true).putInt("lastNak", p.nak).putInt("lastSign", p.sign).apply();
        startServiceCompat(); refresh(); Toast.makeText(this, "Наблюдение включено", Toast.LENGTH_SHORT).show();
    }
    private void stopWatch() {
        prefs.edit().putBoolean("running", false).apply(); stopService(new Intent(this, LagnaService.class));
        AlarmManager am = (AlarmManager)getSystemService(ALARM_SERVICE); am.cancel(LagnaService.boundaryPending(this)); refresh(); Toast.makeText(this, "Наблюдение остановлено", Toast.LENGTH_SHORT).show();
    }
    private void startServiceCompat() { Intent i = new Intent(this, LagnaService.class); if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i); }
    private void refresh() {
        if (headline == null) return;
        long now = System.currentTimeMillis(); AstroCalc.Position p = AstroCalc.position(now, getLat(), getLon());
        headline.setText(AstroCalc.NAMES[p.nak] + "  •  " + AstroCalc.SIGNS[p.sign]);
        details.setText("Накшатра №" + (p.nak + 1) + ": " + AstroCalc.NAMES[p.nak] + "\nУправитель накшатры: " + AstroCalc.NAK_LORDS[p.nak] + "\nЗнак: " + AstroCalc.SIGNS[p.sign] + "\nЛагнеш: " + AstroCalc.SIGN_LORDS[p.sign]);
        boolean on = prefs.getBoolean("running", false); runningText.setText(on ? "● НАБЛЮДЕНИЕ АКТИВНО" : "○ Наблюдение выключено");
        if (on) { long boundary = AstroCalc.nextBoundary(now, getLat(), getLon()); next.setText("Следующий переход: " + AstroCalc.dateTime(boundary) + "\nОсталось: " + Math.max(0, (boundary-now)/1000) + " сек."); }
        else next.setText("Нажми СТАРТ — приложение сообщит о смене накшатры или знака.");
    }
}
