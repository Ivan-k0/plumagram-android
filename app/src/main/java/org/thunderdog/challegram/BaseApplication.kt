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
 *
 * File created on 05/04/2015 at 08:53
 */
package org.thunderdog.challegram

import android.content.Context
import androidx.work.Configuration
import tgx.flavor.TgxApplication

class BaseApplication : TgxApplication(), Configuration.Provider {
  override fun attachBaseContext(base: Context) {
    super.attachBaseContext(base)
    // TGx101 (user 2026-12-15): a crash opens the crash screen at once, in a process of its own («:crash»), which starts
    // nothing of the app. Its handler goes first: the journal's and the crash file's wrap it and run before it
    crashProcess = call("isCrashProcess", Context::class.java, base) == true
    if (crashProcess) return
    call("install", Context::class.java, base)
    diag("start", Context::class.java, base) // TGx101: only in diagnostics builds
  }

  private var crashProcess = false

  private fun call(method: String, type: Class<*>, arg: Any): Any? = try {
    Class.forName("org.thunderdog.challegram.Tgx101CrashScreen").getMethod(method, type).invoke(null, arg)
  } catch (t: Throwable) {
    android.util.Log.w("tgx", "crash screen $method", t)
    null
  }

  override fun onCreate() {
    if (crashProcess) {
      super.onCreate()
      return
    }
    call("track", android.app.Application::class.java, this)
    diag("mark", String::class.java, "Application.onCreate …")
    super.onCreate()
    diag("mark", String::class.java, "Application.onCreate: base ready")
    diag("attach", android.app.Application::class.java, this) // TGx101: lifecycle, screen and UI stall log (diagnostics builds only)
    // TGx101: startup lives in BaseApplicationStartup and is called by name. On Android 4 this class is
    // verified before MultiDex adds the secondary dex files, so it must not reference the rest of the app.
    Class.forName(javaClass.name + "Startup").getMethod("onCreate", android.app.Application::class.java).invoke(null, this)
  }

  /** TGx101 (BlackBerry Z30, Android 4.3, 2026-10-06: NoClassDefFoundError at start): Tgx101Diag is called by name too —
   *  a direct reference failed verification whenever the class landed outside the main dex. */
  private fun diag(method: String, type: Class<*>, arg: Any) {
    try {
      Class.forName("org.thunderdog.challegram.Tgx101Diag").getMethod(method, type).invoke(null, arg)
    } catch (t: Throwable) {
      android.util.Log.w("tgx", "diag $method", t)
    }
  }

  override fun onTrimMemory(level: Int) {
    super.onTrimMemory(level)
    if (crashProcess) return
    // TGx101: by name, like the startup — this class must not reference the rest of the app (Android 4, see onCreate)
    try {
      Class.forName("org.thunderdog.challegram.telegram.TdlibManager").getMethod("trimMemory", Int::class.javaPrimitiveType).invoke(null, level)
    } catch (t: Throwable) {
      android.util.Log.w("tgx", "trimMemory", t)
    }
    try {
      Class.forName("org.thunderdog.challegram.util.text.CodeHighlighter").getMethod("trimMemory", Int::class.javaPrimitiveType).invoke(null, level)
    } catch (t: Throwable) {
      android.util.Log.w("tgx", "trimMemory", t)
    }
  }

  override val workManagerConfiguration: Configuration
    get() = Configuration.Builder().build()
}
