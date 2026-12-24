package com.example.mobilepro.domain

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object MobileProEngine {

    fun readDiagnostics(context: Context, dataSavedBytes: Long = 0L): MobileNetworkDiag {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val net = cm?.activeNetwork
        val caps = net?.let { cm.getNetworkCapabilities(it) }
        val connType = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Seluler (4G/5G)"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Terhubung"
        }
        val isOffline = caps == null
        val isMetered = cm?.isActiveNetworkMetered == true
        val isRoaming = caps != null && !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_ROAMING)

        val batIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
        val tempTenths = batIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val status = batIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val localIp = runCatching {
            NetworkInterface.getNetworkInterfaces()?.toList()
                ?.flatMap { it.inetAddresses.toList() }
                ?.firstOrNull { !it.isLoopbackAddress && it is Inet4Address }
                ?.hostAddress ?: "-"
        }.getOrDefault("-")

        return MobileNetworkDiag(
            connectionType = connType,
            isOffline = isOffline,
            isMetered = isMetered,
            isRoaming = isRoaming,
            localIp = localIp,
            batteryPercent = pct,
            batteryTempC = tempTenths / 10f,
            isCharging = charging,
            dataSavedBytes = dataSavedBytes
        )
    }

    fun buildMobileInjectionJs(settings: MobileProSettings, forceDesktop: Boolean): String {
        val spoofW = settings.viewportSpoofWidthPx.coerceIn(720, 1920)
        val fontZoom = settings.quickFontZoomPercent.coerceIn(50, 200)
        return """
            (function(){
              var vp=document.querySelector('meta[name="viewport"]');
              if(${settings.forcePinchToZoom}){
                if(!vp){vp=document.createElement('meta');vp.name='viewport';document.head&&document.head.appendChild(vp);}
                if(${settings.enableViewportSpoofing} || $forceDesktop){
                  vp.setAttribute('content','width=$spoofW,user-scalable=yes,maximum-scale=5.0');
                }else{
                  var c=(vp.getAttribute('content')||'width=device-width,initial-scale=1.0')
                    .replace(/user-scalable\s*=\s*(no|0)/gi,'user-scalable=yes')
                    .replace(/maximum-scale\s*=\s*[\d.]+/gi,'maximum-scale=5.0');
                  vp.setAttribute('content',c);
                }
              }
              if($fontZoom!==100 && document.documentElement){
                document.documentElement.style.webkitTextSizeAdjust='$fontZoom%';
                document.documentElement.style.fontSize='$fontZoom%';
              }
              if(${settings.cellularDataSaver}){
                document.querySelectorAll('img').forEach(function(img){img.loading='lazy';});
              }
              if(${settings.videoLongPress2xSpeed} || ${settings.videoDoubleTapSeekSec > 0}){
                var seekSec=${settings.videoDoubleTapSeekSec.coerceIn(5, 30)};
                document.querySelectorAll('video').forEach(function(v){
                  if(v.dataset.wbMobileBound) return;
                  v.dataset.wbMobileBound='1';
                  var lastTap=0, holdTimer=null;
                  v.addEventListener('touchend',function(e){
                    clearTimeout(holdTimer);
                    if(v.playbackRate===2) v.playbackRate=1;
                    var now=Date.now();
                    if(now-lastTap<300 && e.changedTouches && e.changedTouches.length){
                      var rect=v.getBoundingClientRect();
                      var x=e.changedTouches[0].clientX-rect.left;
                      v.currentTime=Math.max(0,v.currentTime+(x<rect.width/2?-seekSec:seekSec));
                    }
                    lastTap=now;
                  });
                  v.addEventListener('touchstart',function(){
                    if(${settings.videoLongPress2xSpeed}){
                      holdTimer=setTimeout(function(){v.playbackRate=2;},450);
                    }
                  });
                });
              }
              return 'MOBILE_OK';
            })();
        """.trimIndent()
    }

    fun buildPortableBackupZip(
        settings: MobileProSettings,
        bookmarkCount: Int,
        historyCount: Int,
        siteOverrides: Map<String, Boolean>,
        bookmarksJson: String
    ): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            val manifest = JSONObject().apply {
                put("app", "WBroser")
                put("exportedAtMs", System.currentTimeMillis())
                put("bookmarkCount", bookmarkCount)
                put("historyCount", historyCount)
                put("profile", settings.activeProfile.name)
            }.toString(2)
            zos.putNextEntry(ZipEntry("manifest.json"))
            zos.write(manifest.toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            val prefs = JSONObject().apply {
                put("bottomAddressBar", settings.bottomAddressBar)
                put("globalDesktopDefault", settings.globalDesktopDefault)
                put("cellularDataSaver", settings.cellularDataSaver)
                put("wifiOnlyDownloadMbThreshold", settings.wifiOnlyDownloadMbThreshold)
                put("quickFontZoomPercent", settings.quickFontZoomPercent)
                put("siteOverrides", JSONObject().apply {
                    siteOverrides.forEach { (k, v) -> put(k, v) }
                })
            }.toString(2)
            zos.putNextEntry(ZipEntry("mobile_settings.json"))
            zos.write(prefs.toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("bookmarks.json"))
            zos.write(bookmarksJson.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        return baos.toByteArray()
    }

    fun formatSavedBytes(bytes: Long): String = when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
        else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
    }
}
