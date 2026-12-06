package app.facet.kit;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

/**
 * 伪装桌面快捷方式的透明中转页：不进最近任务、无界面闪烁。
 * 通过 root 的 am start --user <uid> -n <pkg>/<cls> 直接拉起目标用户空间的应用，
 * 绕过 HyperOS / MIUI XSpaceManagerServiceImpl 的「选择双开应用」弹窗。
 */
public class LaunchActivity extends Activity {
    static final String EXTRA_PKG = "pkg";
    static final String EXTRA_CLS = "cls";
    static final String EXTRA_UID = "uid";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent in = getIntent();
        String pkg = in != null ? in.getStringExtra(EXTRA_PKG) : null;
        String cls = in != null ? in.getStringExtra(EXTRA_CLS) : null;
        int uid = in != null ? in.getIntExtra(EXTRA_UID, 0) : 0;

        if (pkg != null && !pkg.isEmpty()) {
            launch(pkg, cls, uid);
        }
        finish();
    }

    private void launch(String pkg, String cls, int uid) {
        if (cls != null && !cls.isEmpty()) {
            final String target = pkg + "/" + cls;
            final String cmd = "am start --user " + uid + " -n " + shellQuote(target);
            new Thread(() -> {
                try {
                    ThemeIcons.su(cmd);
                } catch (Exception e) {
                    if (uid == 0) {
                        fallbackStartUser0(pkg, cls);
                    } else {
                        runOnUiThread(() -> Toast.makeText(getApplicationContext(),
                                "启动失败：" + e.getMessage(), Toast.LENGTH_SHORT).show());
                    }
                }
            }).start();
            return;
        }
        if (uid == 0) {
            fallbackStartUser0(pkg, null);
        }
    }

    private void fallbackStartUser0(String pkg, String cls) {
        try {
            Intent i;
            if (cls != null && !cls.isEmpty()) {
                i = new Intent(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_LAUNCHER)
                        .setComponent(new ComponentName(pkg, cls));
            } else {
                i = getPackageManager().getLaunchIntentForPackage(pkg);
            }
            if (i != null) {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                startActivity(i);
            }
        } catch (Throwable ignored) {
        }
    }

    private static String shellQuote(String s) {
        return "'" + s.replace("'", "'\\''") + "'";
    }
}
