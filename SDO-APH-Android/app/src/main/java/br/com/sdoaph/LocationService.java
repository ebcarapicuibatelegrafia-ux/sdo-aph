package br.com.sdoaph;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.location.*;
import android.os.*;
import org.json.*;

public class LocationService extends Service {
  private LocationManager lm;
  private LocationListener listener;
  private PowerManager.WakeLock wakeLock;
  private static final int NOTIFY_ID = 7301;
  private String sessionId = "";
  private Location lastSaved;
  private boolean foreground;

  @Override public void onCreate() {
    super.onCreate();
    createChannel();
    Notification n = new Notification.Builder(this, "sdo_gps")
      .setContentTitle("SDO APH — GPS ativo")
      .setContentText("Rastreamento da viatura em andamento")
      .setSmallIcon(android.R.drawable.ic_menu_mylocation)
      .setOngoing(true).build();
    try {
      if (Build.VERSION.SDK_INT >= 29) startForeground(NOTIFY_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
      else startForeground(NOTIFY_ID, n);
      foreground = true;
    } catch (Exception e) { stopSelf(); } // ex.: permissão revogada

    try {
      PowerManager pm = (PowerManager)getSystemService(POWER_SERVICE);
      wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SDOAPH:Location");
      wakeLock.setReferenceCounted(false);
      wakeLock.acquire(12L * 60L * 60L * 1000L);
    } catch (Exception ignored) {}

    lm = (LocationManager)getSystemService(LOCATION_SERVICE);
    listener = new LocationListener() {
      @Override public void onLocationChanged(Location loc) { store(loc); }
      @Override public void onProviderEnabled(String p) {}
      @Override public void onProviderDisabled(String p) {}
      @Override public void onStatusChanged(String p, int s, Bundle b) {}
    };
  }

  @Override public int onStartCommand(Intent intent, int flags, int startId) {
    if (intent != null && intent.hasExtra("session_id")) {
      sessionId = intent.getStringExtra("session_id");
      getSharedPreferences("sdo_gps", MODE_PRIVATE).edit().putString("active_session", sessionId).apply();
    } else if (sessionId.isEmpty()) {
      sessionId = getSharedPreferences("sdo_gps", MODE_PRIVATE).getString("active_session", "");
    }
    if (!foreground || !GpsStore.valid(sessionId)) { stopSelf(); return START_NOT_STICKY; }
    try {
      boolean fine = checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED;
      boolean coarse = checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED;
      if (fine || coarse) {
        lm.removeUpdates(listener);
        // Distância mínima 0: com a viatura parada ainda chegam pontos (necessário para detectar paradas).
        if (fine && lm.getAllProviders().contains(LocationManager.GPS_PROVIDER))
          lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 3000, 0, listener, Looper.getMainLooper());
        if (lm.getAllProviders().contains(LocationManager.NETWORK_PROVIDER))
          lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 5000, 0, listener, Looper.getMainLooper());
      } else {
        stopSelf();
        return START_NOT_STICKY;
      }
    } catch (Exception e) { stopSelf(); return START_NOT_STICKY; }
    return START_STICKY;
  }

  private void store(Location l) {
    if (sessionId.isEmpty()) return;
    // Grava ao se mover 3 m ou, parado, a cada 15 s.
    if (lastSaved != null && l.distanceTo(lastSaved) < 3 && l.getTime() - lastSaved.getTime() < 15000) return;
    try {
      JSONObject o = new JSONObject();
      o.put("lat", l.getLatitude()); o.put("lon", l.getLongitude());
      o.put("accuracy", l.hasAccuracy() ? l.getAccuracy() : 999);
      o.put("time", l.getTime());
      GpsStore.append(this, sessionId, l.getTime(), o);
      lastSaved = l;
    } catch (Exception ignored) {}
  }

  private void createChannel() {
    if (Build.VERSION.SDK_INT >= 26) {
      NotificationChannel c = new NotificationChannel("sdo_gps", "Rastreamento SDO", NotificationManager.IMPORTANCE_LOW);
      ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
    }
  }

  @Override public void onDestroy() {
    if (lm != null && listener != null) try { lm.removeUpdates(listener); } catch(Exception ignored) {}
    if (wakeLock != null && wakeLock.isHeld()) try { wakeLock.release(); } catch(Exception ignored) {}
    getSharedPreferences("sdo_gps", MODE_PRIVATE).edit().remove("active_session").apply();
    super.onDestroy();
  }

  @Override public android.os.IBinder onBind(Intent i) { return null; }
}
