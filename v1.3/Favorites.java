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
                    .setPositiveButton("删除", (confirm,j) -> store.edit().remove(key).apply()).show());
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

    private void list() {
        List<String> keys = new ArrayList<>(store.getAll().keySet());
        AlertDialog.Builder dialog = new AlertDialog.Builder(activity)
                .setTitle("收藏夹").setNegativeButton("关闭", null);
        if (keys.isEmpty()) {
            dialog.setMessage("搜索地点或长按地图选点，再点「收藏」。").show();
            return;
        }
        keys.sort((a,b) -> store.getString(a,"").compareToIgnoreCase(store.getString(b,"")));
        String[] labels = new String[keys.size()];
        for (int i=0; i<labels.length; i++) {
            String key = keys.get(i);
            labels[i] = store.getString(key, "") + "\n" + key.replace(",", ", ");
        }
        dialog.setItems(labels, (d,i) -> {
            String key = keys.get(i);
            String[] coords = key.split(",");
            activity.chooseFavorite(Double.parseDouble(coords[0]), Double.parseDouble(coords[1]),
                    store.getString(key, ""));
            Toast.makeText(activity, "点「收藏」可改名或删除", Toast.LENGTH_SHORT).show();
        }).show();
    }
}
