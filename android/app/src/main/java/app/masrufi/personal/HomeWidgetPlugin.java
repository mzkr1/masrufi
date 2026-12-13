package app.masrufi.personal;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/** Lets the page feed the home-screen widget, and tells it when the widget's + button opened the app. */
@CapacitorPlugin(name = "HomeWidget")
public class HomeWidgetPlugin extends Plugin {

    private static final String[] KEYS = {"title", "todayLbl", "monthLbl", "addLbl", "today", "month", "zero", "date", "skin", "addFg"};
    private boolean pendingAdd;

    @Override
    public void load() {
        Intent i = getActivity().getIntent();
        if (isAdd(i)) {
            pendingAdd = true;
            i.setAction(Intent.ACTION_MAIN);
        }
    }

    @Override
    protected void handleOnNewIntent(Intent intent) {
        super.handleOnNewIntent(intent);
        if (!isAdd(intent)) return;
        if (hasListeners("add")) notifyListeners("add", new JSObject());
        else pendingAdd = true;
    }

    private static boolean isAdd(Intent i) {
        return i != null && MasrufiWidget.ACTION_ADD.equals(i.getAction());
    }

    /** Returns {add: true} once if the app was opened from the widget's + button. */
    @PluginMethod
    public void pending(PluginCall call) {
        JSObject r = new JSObject();
        r.put("add", pendingAdd);
        pendingAdd = false;
        call.resolve(r);
    }

    @PluginMethod
    public void update(PluginCall call) {
        Context ctx = getContext();
        SharedPreferences.Editor e = ctx.getSharedPreferences(MasrufiWidget.PREFS, Context.MODE_PRIVATE).edit();
        for (String k : KEYS) {
            String v = call.getString(k);
            if (v != null) e.putString(k, v);
        }
        e.putBoolean("rtl", Boolean.TRUE.equals(call.getBoolean("rtl", false)));
        e.apply();
        MasrufiWidget.refresh(ctx);
        call.resolve();
    }
}
