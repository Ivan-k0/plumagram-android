package org.thunderdog.challegram.navigation;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.View;

import androidx.annotation.NonNull;

import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.unsorted.Settings;

import me.vkryl.core.ColorUtils;

/**
 * TGx101 (user 2026-12-23 «делать нужно вот как в оригинальном Телеграме»): the screen runs on under the system's three
 * buttons and fades into its own colour there. Numbers of the reference (ActionBarLayout.drawNavigationBarGradient, 13.4.6):
 * a third taller than the bar, from a tenth of the colour to all of it at 88 %, and nothing for a bar lower than 32 dp —
 * by the bar's height, not by the navigation mode, which some phones tell wrong. It is the foreground of the screen's own
 * view, so it slides away together with the screen.
 */
public final class Tgx101NavShade extends Drawable {
  public static final float BUTTONS_FROM_DP = 32f;

  /** the height of a bar with buttons at the bottom; 0 with gestures, or where the window ends above the bar */
  public static int buttonsHeight (BaseActivity context) {
    if (context == null || context.getRootView() == null || !Settings.instance().useEdgeToEdge()) return 0;
    int height = context.getRootView().getSystemInsetsWithoutIme().bottom;
    return height >= Screen.dp(BUTTONS_FROM_DP) ? height : 0;
  }

  public static void attach (ViewController<?> c) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || !c.supportsBottomInset()) return;
    View view = c.getValue();
    if (view.getForeground() == null) view.setForeground(new Tgx101NavShade(c));
    else view.invalidate(); // the bar's height came or changed (Android 8: after the first frame), the view itself may keep its size
  }

  private final ViewController<?> controller;
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Matrix matrix = new Matrix();
  private LinearGradient gradient;
  private int height, color;

  private Tgx101NavShade (ViewController<?> controller) {
    this.controller = controller;
  }

  @Override
  public void draw (@NonNull Canvas c) {
    if (Settings.instance().tgx101NavBarColor() != Settings.TGX101_NAVBAR_CLEAR || !controller.tgx101NeedNavShade()) return;
    int bar = buttonsHeight(controller.context());
    if (bar == 0) return;
    int height = (int) (bar * 1.33f), color = controller.tgx101NavShadeColor();
    if (gradient == null || this.height != height || this.color != color) {
      this.height = height;
      this.color = color;
      gradient = new LinearGradient(0, 0, 0, height, new int[] {ColorUtils.alphaColor(.1f, color), color}, new float[] {0f, .88f}, Shader.TileMode.CLAMP);
      paint.setShader(gradient);
    }
    int bottom = getBounds().bottom;
    matrix.setTranslate(0, bottom - height);
    gradient.setLocalMatrix(matrix);
    c.drawRect(getBounds().left, bottom - height, getBounds().right, bottom, paint);
  }

  @Override
  public void setAlpha (int alpha) { }

  @Override
  public void setColorFilter (ColorFilter colorFilter) { }

  @Override
  public int getOpacity () {
    return PixelFormat.TRANSLUCENT;
  }
}
