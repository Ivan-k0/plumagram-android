/*
 * This file is a part of Telegram X
 * Copyright © 2014 (tgx-android@pm.me)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package org.thunderdog.challegram

import android.app.Application
import android.content.Context
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.android.asCoroutineDispatcher
import org.thunderdog.challegram.push.FirebaseDeviceTokenRetriever
import org.thunderdog.challegram.service.PushHandler
import org.thunderdog.challegram.unsorted.AppContext
import org.thunderdog.challegram.unsorted.DeviceTokenRetrieverInstance
import org.thunderdog.challegram.unsorted.Settings
import tgx.bridge.*
import tgx.extension.TelegramXExtension

/** TGx101: what BaseApplication.onCreate used to do; called by name from there (see the comment in BaseApplication). */
object BaseApplicationStartup {
  lateinit var scope: CoroutineScope

  @JvmStatic
  fun onCreate(application: Application) {
    val applicationContext = application.applicationContext
    // TGx101 (journal of a Lenovo S820, Android 4.2, 2026-12-29: 1.8 s of the start): Dispatchers.Main is looked for through
    // META-INF/services, and Android 4 reads and checks the list of all the apk's files for that, 6700 of them. The same
    // main thread's queue is given at once there
    scope = if (android.os.Build.VERSION.SDK_INT >= 21) {
      MainScope()
    } else {
      CoroutineScope(SupervisorJob() + android.os.Handler(android.os.Looper.getMainLooper()).asCoroutineDispatcher("main"))
    }

    // TGx101: OpenStreetMap tiles require an identifying user agent
    org.osmdroid.config.Configuration.getInstance().userAgentValue = application.packageName
    Tgx101Diag.mark("start: maps ready")

    PushManagerBridge.initialize(
      scope,

      object : PushManagerFactory {
        override fun onCreatePushManager(): PushManager =
          PushHandler()
      },
      object : DeviceTokenRetrieverFactory {
        override fun onCreateNewTokenRetriever(context: Context): DeviceTokenRetriever {
          val defaultTokenRetriever = FirebaseDeviceTokenRetriever()
          val tokenRetriever = TelegramXExtension.createNewTokenRetriever(context)
          return tokenRetriever?.takeIf {
            !BuildConfig.EXPERIMENTAL && (
              Settings.instance().isExperimentEnabled(Settings.EXPERIMENT_FLAG_FORCE_ALTERNATIVE_PUSH_SERVICE) ||
              !defaultTokenRetriever.isAvailable(applicationContext)
            )
          } ?: defaultTokenRetriever
        }
      }
    )

    Tgx101Diag.mark("start: push ready")
    AppContext.init(applicationContext)
    org.thunderdog.challegram.proxy.Tgx101WebProxy.init() // TGx101: WEB proxy carrier follows the current proxy
    Tgx101Diag.mark("Application.onCreate: UI ready")

    if (!BuildConfig.EXPERIMENTAL) {
      val deviceTokenRetriever = DeviceTokenRetrieverInstance.get()
      TelegramXExtension.configure(application, deviceTokenRetriever)
      if (deviceTokenRetriever !is FirebaseDeviceTokenRetriever) {
        FirebaseMessaging.getInstance().isAutoInitEnabled = false
      }
    }
    // TGx101: the local WebSocket proxy for TDLib (MagiX → «Data and network»), once startup is done
    android.os.Handler(android.os.Looper.getMainLooper()).post {
      org.thunderdog.challegram.Tgx101WsProxy.startIfEnabled()
    }
  }
}
