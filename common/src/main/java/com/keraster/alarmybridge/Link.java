package com.keraster.alarmybridge;

import android.content.Context;
import android.content.SharedPreferences;
import com.google.android.gms.wearable.Wearable;
import com.google.android.gms.wearable.PutDataRequest;
import java.nio.charset.StandardCharsets;

public final class Link {
    public static final String STATE = "/alarmy-bridge/state", QUERY = "/alarmy-bridge/query",
            ACK = "/alarmy-bridge/ack", TEST = "/alarmy-bridge/test";
    public static SharedPreferences prefs(Context c) { return c.getSharedPreferences("bridge", Context.MODE_PRIVATE); }
    /** Durable latest state: delivered after reconnect without an idle polling loop. */
    public static void saveState(Context c, String payload) {
        var request = PutDataRequest.create(STATE).setData(payload.getBytes(StandardCharsets.UTF_8)).setUrgent();
        Wearable.getDataClient(c).putDataItem(request).addOnFailureListener(e -> error(c, e.toString()));
    }
    public static void send(Context c, String path, String payload) {
        Wearable.getNodeClient(c).getConnectedNodes().addOnSuccessListener(nodes -> {
            prefs(c).edit().putInt("nodes", nodes.size()).apply();
            for (var node : nodes) Wearable.getMessageClient(c).sendMessage(node.getId(), path,
                    payload.getBytes(StandardCharsets.UTF_8)).addOnFailureListener(e -> error(c, e.toString()));
        }).addOnFailureListener(e -> error(c, e.toString()));
    }
    public static void error(Context c, String s) { prefs(c).edit().putString("error", s).apply(); android.util.Log.e("AlarmyBridge", s); }
}
