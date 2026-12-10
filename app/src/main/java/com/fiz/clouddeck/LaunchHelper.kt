package com.fiz.clouddeck

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object LaunchHelper {
    fun launch(ctx: Context, g: Game) {
        val pkg = g.packageName.ifBlank { g.platform.defaultPackage }
        if (pkg.isBlank()) {
            Toast.makeText(ctx, "Package kosong — edit game dulu", Toast.LENGTH_SHORT).show()
            return
        }
        val pm = ctx.packageManager
        val installed = try {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(pkg, 0); true
        } catch (e: Exception) { false }

        if (!installed) {
            Toast.makeText(ctx, "$pkg belum terinstall", Toast.LENGTH_LONG).show()
            try {
                ctx.startActivity(Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=$pkg"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (e: Exception) {}
            return
        }

        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(pkg)
        if (g.activityClass.isNotBlank()) {
            intent.setClassName(pkg, g.activityClass)
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (g.hostIp.isNotBlank()) {
            intent.putExtra("host", g.hostIp)
            intent.putExtra("Host", g.hostIp)
            intent.putExtra("host_ip", g.hostIp)
            intent.putExtra("ip", g.hostIp)
        }
        try {
            ctx.startActivity(intent)
        } catch (e: Exception) {
            val fb = pm.getLaunchIntentForPackage(pkg)
            if (fb != null) {
                fb.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ctx.startActivity(fb)
            } else {
                Toast.makeText(ctx, "Launch gagal: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}
