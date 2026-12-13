package app.masrufi.personal;

import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/**
 * Switches the launcher icon to match the app's colour theme. Each theme has an
 * activity-alias in the manifest; exactly one is enabled. The switch is made
 * when the app goes to the background, because some launchers close an app
 * whose launcher entry changes while it is on screen.
 */
@CapacitorPlugin(name = "AppIcon")
public class AppIconPlugin extends Plugin {

    static final String[] SKINS = {"emerald", "purple", "ocean", "coral", "gold", "rose", "graphite", "coffee"};
    private static final String PREFS = "masrufi_icon";

    @PluginMethod
    public void set(PluginCall call) {
        String name = call.getString("name", "emerald");
        boolean known = false;
        for (String s : SKINS) known |= s.equals(name);
        if (!known) {
            call.reject("unknown icon");
            return;
        }
        getContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("want", name).apply();
        call.resolve();
    }

    @PluginMethod
    public void get(PluginCall call) {
        JSObject r = new JSObject();
        r.put("name", current(getContext()));
        call.resolve(r);
    }

    @Override
    protected void handleOnStop() {
        super.handleOnStop();
        apply(getContext());
    }

    private static ComponentName alias(Context ctx, String s) {
        return new ComponentName(ctx.getPackageName(), "app.masrufi.personal.Icon_" + s);
    }

    private static boolean enabled(PackageManager pm, ComponentName cn, String s) {
        int st = pm.getComponentEnabledSetting(cn);
        if (st == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT) return "emerald".equals(s);
        return st == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
    }

    static String current(Context ctx) {
        PackageManager pm = ctx.getPackageManager();
        for (String s : SKINS) if (enabled(pm, alias(ctx, s), s)) return s;
        return "emerald";
    }

    static void apply(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String want = p.getString("want", null);
        if (want == null) return;
        PackageManager pm = ctx.getPackageManager();
        if (enabled(pm, alias(ctx, want), want) && want.equals(current(ctx))) {
            boolean others = false;
            for (String s : SKINS) if (!s.equals(want) && enabled(pm, alias(ctx, s), s)) others = true;
            if (!others) return;
        }
        // Enable the new entry first so the app is never left without one.
        pm.setComponentEnabledSetting(alias(ctx, want), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
        for (String s : SKINS) {
            if (s.equals(want)) continue;
            ComponentName cn = alias(ctx, s);
            if (enabled(pm, cn, s)) pm.setComponentEnabledSetting(cn, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
        }
    }
}
