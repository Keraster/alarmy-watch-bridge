package com.keraster.alarmybridge;

/** Pure notification matching; never use notification text, which varies by language/task. */
public final class AlarmRule {
    public static final String PACKAGE = "droom.sleepIfUCan";
    public static boolean matches(String pkg, String channel, int id, boolean summary,
                                  String learnedChannel, int learnedId) {
        return PACKAGE.equals(pkg) && !summary && learnedChannel != null
                && learnedChannel.equals(channel) && id == learnedId;
    }
    public static boolean acceptRevision(long previous, long incoming) { return incoming > previous; }
}
