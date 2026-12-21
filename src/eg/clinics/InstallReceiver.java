package eg.clinics;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.widget.Toast;

public class InstallReceiver extends BroadcastReceiver {
    public static final String ACTION_RESULT = "eg.clinics.INSTALL_RESULT";

    @Override
    public void onReceive(Context c, Intent i) {
        try {
            if (i == null) return;
            int status = i.getIntExtra(PackageInstaller.EXTRA_STATUS, Integer.MIN_VALUE);
            String msg = i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
            if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                Intent conf = null;
                try { conf = (Intent) i.getParcelableExtra(Intent.EXTRA_INTENT); } catch (Throwable t) { }
                if (conf != null) {
                    conf.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    try { c.startActivity(conf); } catch (Throwable t) { }
                }
                return;
            }
            if (status == PackageInstaller.STATUS_SUCCESS) {
                MainActivity.installStatus = "التحديث اتثبت";
                Toast.makeText(c, "اتثبت التحديث", Toast.LENGTH_LONG).show();
            } else {
                MainActivity.installStatus = "التثبيت فشل (كود " + status + ")" + (msg == null ? "" : ": " + msg);
                Toast.makeText(c, "التثبيت فشل: كود " + status, Toast.LENGTH_LONG).show();
            }
        } catch (Throwable t) { }
    }
}
