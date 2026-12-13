package app.masrufi.personal;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.RemoteViews;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Home-screen widget: today's and this month's spending, and a + button that
 * opens the app on a new expense. The page writes the figures (already
 * formatted, in the user's language) through HomeWidgetPlugin; the widget only
 * shows them, falling back to zero once the day or month they belong to is over.
 */
public class MasrufiWidget extends AppWidgetProvider {

    public static final String ACTION_ADD = "app.masrufi.personal.ADD";
    static final String PREFS = "masrufi_widget";

    @Override
    public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
        for (int id : ids) mgr.updateAppWidget(id, build(ctx));
    }

    static void refresh(Context ctx) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(ctx, MasrufiWidget.class));
        for (int id : ids) mgr.updateAppWidget(id, build(ctx));
    }

    private static int res(Context ctx, String name, int fallback) {
        int id = ctx.getResources().getIdentifier(name, "drawable", ctx.getPackageName());
        return id != 0 ? id : fallback;
    }

    static RemoteViews build(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String now = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        String date = p.getString("date", "");
        String zero = p.getString("zero", "0");
        String today = now.equals(date) ? p.getString("today", zero) : zero;
        String month = date.length() >= 7 && now.startsWith(date.substring(0, 7)) ? p.getString("month", zero) : zero;
        String skin = p.getString("skin", "emerald");

        RemoteViews v = new RemoteViews(ctx.getPackageName(), R.layout.widget_masrufi);
        v.setTextViewText(R.id.w_title, p.getString("title", "Masrufi"));
        v.setTextViewText(R.id.w_today_lbl, p.getString("todayLbl", "Today"));
        v.setTextViewText(R.id.w_month_lbl, p.getString("monthLbl", "This month"));
        v.setTextViewText(R.id.w_today, today);
        v.setTextViewText(R.id.w_month, month);
        v.setContentDescription(R.id.w_add, p.getString("addLbl", "Add"));
        v.setImageViewResource(R.id.w_bg, res(ctx, "widget_bg_" + skin, R.drawable.widget_bg_emerald));
        v.setImageViewResource(R.id.w_add_bg, res(ctx, "widget_btn_" + skin, R.drawable.widget_btn_emerald));
        v.setImageViewResource(R.id.w_logo, "emerald".equals(skin) ? R.drawable.ic_logo : res(ctx, "ic_logo_" + skin, R.drawable.ic_logo));
        v.setTextColor(R.id.w_add_txt, (int) Long.parseLong(p.getString("addFg", "FF0B3D2E"), 16));
        v.setInt(R.id.w_root, "setLayoutDirection", p.getBoolean("rtl", false) ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        Intent open = new Intent(ctx, MainActivity.class).setAction(Intent.ACTION_MAIN).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        v.setOnClickPendingIntent(R.id.w_root, PendingIntent.getActivity(ctx, 0, open, flags));
        Intent add = new Intent(ctx, MainActivity.class).setAction(ACTION_ADD).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        v.setOnClickPendingIntent(R.id.w_add, PendingIntent.getActivity(ctx, 1, add, flags));
        return v;
    }
}
