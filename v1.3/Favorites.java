package com.kankan.globaltraveling;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.widget.*;
import java.util.*;

final class Favorites {
    private final MainActivity activity;
    private final SharedPreferences store;
    private final int unit;

    static void attach(MainActivity activity) {
        Favorites f = new Favorites(activity);
        f.button("收藏", f::edit);
        f.button("收藏夹", f::list);
    }

    private Favorites(MainActivity a) {
        activity = a;
        store = a.getSharedPreferences("NamedFavorites", 0);
        unit = Math.round(4 * a.getResources().getDisplayMetrics().density);
    }

    private void button(String label, Runnable action) {
        LinearLayout row = (LinearLayout) activity.tvStatus.getParent();
        TextView view = new TextView(activity);
        view.setText(label);
        view.setTextSize(14);
        view.setTextColor(0xff1565c0);
        view.setGravity(android.view.Gravity.CENTER);
        view.setPadding(unit*2, 0, unit*2, 0);
        view.setMinWidth(unit*12);
        view.setOnClickListener(v -> action.run());
        row.addView(view, row.getChildCount()-1, new LinearLayout.LayoutParams(-2, unit*12));
    }

    private void edit() {
        double lat = activity.currentLat, lng = activity.currentLng;
        if (lat == 0 || lng == 0) {
            Toast.makeText(activity, "请先选点", Toast.LENGTH_SHORT).show();
            return;
        }
        String key = lat + "," + lng;
        String old = store.getString(key, null);
        EditText input = new EditText(activity);
        input.setSingleLine(true);
        input.setHint("输入地址名称");
        input.setText(old == null ? activity.currentName : old);
        input.selectAll();
        AlertDialog.Builder builder = new AlertDialog.Builder(activity)
                .setTitle(old == null ? "收藏当前选点" : "编辑收藏")
                .setNegativeButton("取消", null).setPositiveButton("保存", null);
        if (old != null) {
            builder.setNeutralButton("删除", (d,i) -> new AlertDialog.Builder(activity)
                    .setMessage("从收藏夹删除「" + old + "」？")
                    .setNegativeButton("取消", null)
                    .setPositiveButton("删除", (confirm,j) -> remove(key)).show());
        }
        AlertDialog dialog = builder.create();
        dialog.setView(input, unit*5, unit*2, unit*5, 0);
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = input.getText().toString().trim();
            if (name.isEmpty()) {
                input.setError("请输入地址名称");
                return;
            }
            store.edit().putString(key, name).apply();
            activity.chooseFavorite(lat, lng, name);
            dialog.dismiss();
            Toast.makeText(activity, "已保存到收藏夹", Toast.LENGTH_SHORT).show();
        });
    }

    private SharedPreferences addresses() {
        return activity.getSharedPreferences("FavoriteAddresses", 0);
    }

    private void remove(String key) {
        store.edit().remove(key).apply();
        addresses().edit().remove(key).apply();
    }

    private int requestId;

    private void list() {
        new FavoriteList().show();
    }

    private final class FavoriteList extends BaseAdapter {
        final List<String> keys = new ArrayList<>(store.getAll().keySet());
        final Set<String> failed = new HashSet<>();
        final SharedPreferences cache = addresses();
        AlertDialog dialog;
        int active;

        void show() {
            keys.sort((a,b) -> store.getString(a,"").compareToIgnoreCase(store.getString(b,"")));
            AlertDialog.Builder builder = new AlertDialog.Builder(activity)
                    .setTitle("收藏夹").setNegativeButton("关闭", null);
            if (keys.isEmpty()) {
                builder.setMessage("搜索地点或长按地图选点，再点「收藏」。").show();
                return;
            }
            ListView list = new ListView(activity);
            list.setAdapter(this);
            dialog = builder.setView(list).show();
            next();
        }

        public int getCount() { return keys.size(); }
        public String getItem(int pos) { return keys.get(pos); }
        public long getItemId(int pos) { return pos; }

        public android.view.View getView(int pos, android.view.View recycled, android.view.ViewGroup parent) {
            String key = getItem(pos);
            String name = store.getString(key, "");
            String address = cache.getString(key, failed.contains(key)
                    ? "暂未获取地址，重新打开收藏夹可重试" : "正在查询地址…");
            LinearLayout row = new LinearLayout(activity);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            LinearLayout details = new LinearLayout(activity);
            details.setOrientation(LinearLayout.VERTICAL);
            details.setPadding(unit*5, unit*3, unit, unit*3);
            TextView title = new TextView(activity);
            title.setTextSize(16);
            title.setTypeface(null, android.graphics.Typeface.BOLD);
            title.setText(name);
            details.addView(title);
            TextView subtitle = new TextView(activity);
            subtitle.setTextSize(13);
            subtitle.setAlpha(0.8f);
            subtitle.setPadding(0, unit, 0, 0);
            subtitle.setText(address);
            details.addView(subtitle);
            details.setOnClickListener(v -> {
                String[] coords = key.split(",");
                activity.chooseFavorite(Double.parseDouble(coords[0]), Double.parseDouble(coords[1]), name);
                dialog.dismiss();
            });
            row.addView(details, new LinearLayout.LayoutParams(0, -2, 1));
            TextView delete = new TextView(activity);
            delete.setText("删除");
            delete.setTextColor(0xffd14343);
            delete.setGravity(android.view.Gravity.CENTER);
            delete.setContentDescription("删除收藏 " + name);
            delete.setOnClickListener(v -> new AlertDialog.Builder(activity)
                    .setTitle("删除收藏？")
                    .setMessage(name + "\n" + cache.getString(key, ""))
                    .setNegativeButton("取消", null)
                    .setPositiveButton("删除", (d,i) -> {
                        remove(key);
                        keys.remove(key);
                        notifyDataSetChanged();
                        if (keys.isEmpty()) dialog.dismiss();
                        Toast.makeText(activity, "已删除收藏", Toast.LENGTH_SHORT).show();
                    }).show());
            row.addView(delete, unit*16, unit*12);
            return row;
        }

        void next() {
            if (!dialog.isShowing() || activity.isDestroyed()) return;
            for (String key : keys) {
                if (cache.contains(key) || failed.contains(key)) continue;
                String[] coords = key.split(",");
                double lat = Double.parseDouble(coords[0]), lng = Double.parseDouble(coords[1]);
                active = ++requestId;
                activity.webView.evaluateJavascript("lookupFavorite("+active+","+lng+","+lat+")", null);
                poll(key, active, 32);
                return;
            }
        }

        void poll(String key, int id, int remaining) {
            activity.webView.postDelayed(() -> {
                if (!dialog.isShowing() || activity.isDestroyed() || id != active) return;
                String script = "window.favoriteResult && favoriteResult.id===" + id
                        + " ? favoriteResult.address : null";
                activity.webView.evaluateJavascript(script, value -> {
                    if (!dialog.isShowing() || activity.isDestroyed() || id != active) return;
                    if (!store.contains(key)) {
                        next();
                        return;
                    }
                    if ((value == null || "null".equals(value)) && remaining > 0) {
                        poll(key, id, remaining-1);
                        return;
                    }
                    String address = "";
                    try {
                        Object result = new org.json.JSONTokener(value == null ? "null" : value).nextValue();
                        if (result instanceof String) address = ((String) result).trim();
                    } catch (org.json.JSONException ignored) {}
                    if (address.isEmpty()) failed.add(key);
                    else cache.edit().putString(key, address).apply();
                    notifyDataSetChanged();
                    next();
                });
            }, 250);
        }
    }
}
