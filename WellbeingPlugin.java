// Android only. Copy to android/app/src/main/java/com/together/app/ (match your package name).
// 1) In MainActivity.onCreate, BEFORE super.onCreate(): registerPlugin(WellbeingPlugin.class);
// 2) In AndroidManifest.xml add: <uses-permission android:name="android.permission.PACKAGE_USAGE_STATS" tools:ignore="ProtectedPermissions"/>
// The user grants "Usage access" once in Android settings (the app opens that screen for them).
package com.together.app;

import android.app.AppOpsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.provider.Settings;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.PluginMethod;
import java.util.*;

@CapacitorPlugin(name = "Wellbeing")
public class WellbeingPlugin extends Plugin {
  private boolean has() {
    AppOpsManager a = (AppOpsManager) getContext().getSystemService(Context.APP_OPS_SERVICE);
    return a.checkOpNoThrow("android:get_usage_stats", android.os.Process.myUid(), getContext().getPackageName()) == AppOpsManager.MODE_ALLOWED;
  }
  private String label(PackageManager pm, String pkg) {
    try { return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString(); } catch (Exception e) { return pkg; }
  }
  @PluginMethod public void hasAccess(PluginCall c) { JSObject r = new JSObject(); r.put("granted", has()); c.resolve(r); }
  @PluginMethod public void openSettings(PluginCall c) {
    Intent i = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS); i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    getContext().startActivity(i); c.resolve();
  }
  @PluginMethod public void getUsage(PluginCall c) {
    if (!has()) { c.reject("no_access"); return; }
    UsageStatsManager u = (UsageStatsManager) getContext().getSystemService(Context.USAGE_STATS_SERVICE);
    PackageManager pm = getContext().getPackageManager();
    Calendar d = Calendar.getInstance(); d.set(Calendar.HOUR_OF_DAY, 0); d.set(Calendar.MINUTE, 0); d.set(Calendar.SECOND, 0);
    long now = System.currentTimeMillis();
    Map<String, Long> m = new HashMap<>();
    for (UsageStats s : u.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, d.getTimeInMillis(), now)) {
      long t = s.getTotalTimeInForeground(); if (t > 0) m.merge(s.getPackageName(), t, Long::sum);
    }
    List<Map.Entry<String, Long>> l = new ArrayList<>(m.entrySet());
    Collections.sort(l, (x, y) -> Long.compare(y.getValue(), x.getValue()));
    JSArray apps = new JSArray(); long total = 0;
    for (Map.Entry<String, Long> e : l) {
      total += e.getValue();
      if (apps.length() < 5) { JSObject o = new JSObject(); o.put("name", label(pm, e.getKey())); o.put("min", e.getValue() / 60000); apps.put(o); }
    }
    String last = ""; UsageEvents ev = u.queryEvents(now - 600000, now); UsageEvents.Event e = new UsageEvents.Event();
    while (ev.hasNextEvent()) { ev.getNextEvent(e); if (e.getEventType() == UsageEvents.Event.ACTIVITY_RESUMED) last = e.getPackageName(); }
    JSObject r = new JSObject(); r.put("total", total / 60000); r.put("apps", apps); r.put("current", last.isEmpty() ? "" : label(pm, last));
    c.resolve(r);
  }
}
