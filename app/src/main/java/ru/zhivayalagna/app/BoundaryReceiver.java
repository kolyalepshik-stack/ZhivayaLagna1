package ru.zhivayalagna.app;

import android.content.*;
import android.app.*;
import android.os.Build;

public class BoundaryReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        SharedPreferences prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE);
        if (intent != null && Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            if (prefs.getBoolean("running", false)) startServiceCompat(context);
            return;
        }
        if (intent != null && (Intent.ACTION_TIME_CHANGED.equals(intent.getAction()) || Intent.ACTION_TIMEZONE_CHANGED.equals(intent.getAction()))) {
            if (prefs.getBoolean("running", false)) startServiceCompat(context);
            return;
        }
        if (!prefs.getBoolean("running", false)) return;
        double lat = Double.longBitsToDouble(prefs.getLong("lat", Double.doubleToLongBits(55.7558)));
        double lon = Double.longBitsToDouble(prefs.getLong("lon", Double.doubleToLongBits(37.6173)));
        AstroCalc.Position p = AstroCalc.position(System.currentTimeMillis(), lat, lon);
        int oldNak = prefs.getInt("lastNak", -1), oldSign = prefs.getInt("lastSign", -1);
        StringBuilder msg = new StringBuilder();
        if (oldNak != -1 && oldNak != p.nak) msg.append("Новая накшатра: ").append(AstroCalc.NAMES[p.nak]).append(". Управитель — ").append(AstroCalc.NAK_LORDS[p.nak]).append(". ");
        if (oldSign != -1 && oldSign != p.sign) msg.append("Новый знак: ").append(AstroCalc.SIGNS[p.sign]).append(". Лагнеш — ").append(AstroCalc.SIGN_LORDS[p.sign]).append(".");
        prefs.edit().putInt("lastNak", p.nak).putInt("lastSign", p.sign).apply();
        if (msg.length() > 0) {
            NotificationManager nm = (NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);
            nm.notify((int)(System.currentTimeMillis() % 100000), LagnaService.notification(context, msg.toString(), LagnaService.CHANNEL_EVENTS, true));
        }
        startServiceCompat(context);
    }
    private void startServiceCompat(Context c) {
        Intent s = new Intent(c, LagnaService.class);
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(s); else c.startService(s);
    }
}
