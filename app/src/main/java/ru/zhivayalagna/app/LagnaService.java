package ru.zhivayalagna.app;

import android.app.*;
import android.content.*;
import android.os.Build;
import android.os.IBinder;

public class LagnaService extends Service {
    static final String CHANNEL_STATUS = "lagna_status";
    static final String CHANNEL_EVENTS = "lagna_events";
    static final int NOTIFICATION_ID = 41;
    static final String ACTION_BOUNDARY = "ru.zhivayalagna.BOUNDARY";
    @Override public void onCreate() {
        super.onCreate(); createChannels();
        startForeground(NOTIFICATION_ID, notification("Наблюдение за Лагной включено", CHANNEL_STATUS, false));
    }
    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        scheduleNext(); return START_STICKY;
    }
    @Override public void onDestroy() { super.onDestroy(); }
    @Override public IBinder onBind(Intent i) { return null; }

    private void createChannels() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager)getSystemService(NOTIFICATION_SERVICE);
            NotificationChannel status = new NotificationChannel(CHANNEL_STATUS, "Работа приложения", NotificationManager.IMPORTANCE_LOW);
            status.setDescription("Постоянное уведомление о работе наблюдателя");
            NotificationChannel events = new NotificationChannel(CHANNEL_EVENTS, "Переходы Лагны", NotificationManager.IMPORTANCE_HIGH);
            events.setDescription("Звук и уведомление при смене накшатры или знака");
            nm.createNotificationChannel(status); nm.createNotificationChannel(events);
        }
    }
    static Notification notification(Context c, String text, String channel, boolean alert) {
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, channel) : new Notification.Builder(c);
        b.setContentTitle("Живая Лагна").setContentText(text).setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setOngoing(!alert).setAutoCancel(alert).setStyle(new Notification.BigTextStyle().bigText(text));
        if (alert) b.setDefaults(Notification.DEFAULT_SOUND | Notification.DEFAULT_VIBRATE);
        return b.build();
    }
    static PendingIntent boundaryPending(Context c) {
        Intent i = new Intent(c, BoundaryReceiver.class).setAction(ACTION_BOUNDARY);
        return PendingIntent.getBroadcast(c, 71, i, PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
    }
    void scheduleNext() {
        SharedPreferences p = getSharedPreferences("prefs", MODE_PRIVATE);
        if (!p.getBoolean("running", false)) { stopSelf(); return; }
        double lat = Double.longBitsToDouble(p.getLong("lat", Double.doubleToLongBits(55.7558)));
        double lon = Double.longBitsToDouble(p.getLong("lon", Double.doubleToLongBits(37.6173)));
        long next = AstroCalc.nextBoundary(System.currentTimeMillis(), lat, lon);
        AlarmManager am = (AlarmManager)getSystemService(ALARM_SERVICE);
        PendingIntent pi = boundaryPending(this);
        if (Build.VERSION.SDK_INT >= 23) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi);
        else if (Build.VERSION.SDK_INT >= 19) am.setExact(AlarmManager.RTC_WAKEUP, next, pi);
        else am.set(AlarmManager.RTC_WAKEUP, next, pi);
        ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).notify(NOTIFICATION_ID,
                notification(this, "Следующий переход: " + AstroCalc.dateTime(next), CHANNEL_STATUS, false));
    }
}
