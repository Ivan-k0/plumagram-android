package org.thunderdog.challegram.player;

import android.opengl.GLES11Ext;
import android.opengl.GLES20;
import android.opengl.Matrix;

import org.thunderdog.challegram.Log;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/**
 * TGx101: draws both cameras of a round into one picture, the same on the screen and in the file, so any app shows it as an
 * ordinary round video. Each GL context needs a painter of its own.
 */
final class Tgx101DualPainter {
  /** a camera's picture */
  static final class Source {
    final float[] matrix = new float[16];
    private final FloatBuffer crop;
    volatile int texture;

    /** {@code width}, {@code height}: of the upright picture; its middle square is taken */
    Source (float width, float height) {
      final float side = Math.min(width, height), w = side / width / 2f, h = side / height / 2f;
      crop = buffer(new float[] {.5f - w, .5f - h, .5f + w, .5f - h, .5f - w, .5f + h, .5f + w, .5f + h});
      Matrix.setIdentityM(matrix, 0);
    }
  }

  private static final float FULL = 1.02f; // the file's circle is a little wider than the one shown, as with one camera
  private static final float RING = .045f; // the window's white edge, of its radius

  private static final String VERTEX =
    "uniform mat4 uMVPMatrix;\n" +
    "uniform mat4 uSTMatrix;\n" +
    "attribute vec4 aPosition;\n" +
    "attribute vec4 aTextureCoord;\n" +
    "varying vec2 vTextureCoord;\n" +
    "varying vec2 vPlace;\n" +
    "void main() {\n" +
    "  gl_Position = uMVPMatrix * aPosition;\n" +
    "  vTextureCoord = (uSTMatrix * aTextureCoord).xy;\n" +
    "  vPlace = aPosition.xy;\n" +
    "}\n";

  private static final String FRAGMENT =
    "#extension GL_OES_EGL_image_external : require\n" +
    "precision highp float;\n" +
    "varying vec2 vTextureCoord;\n" +
    "varying vec2 vPlace;\n" +
    "uniform samplerExternalOES sTexture;\n" +
    "uniform float radius;\n" + // of the circle in the square
    "uniform float soft;\n" + // one pixel
    "uniform float ring;\n" +
    "uniform float outside;\n" + // 1: white around the circle, 0: nothing
    "uniform float alpha;\n" +
    "void main() {\n" +
    "  float far = length(vPlace);\n" +
    "  float inside = 1.0 - smoothstep(radius - soft, radius, far);\n" +
    "  vec3 color = texture2D(sTexture, vTextureCoord).rgb;\n" +
    "  color = mix(color, vec3(1.0), ring > 0.0 ? smoothstep(radius - ring - soft, radius - ring, far) : 0.0);\n" +
    "  gl_FragColor = vec4(mix(vec3(1.0), color, max(inside, 1.0 - outside)), alpha * max(inside, outside));\n" +
    "}\n";

  private static FloatBuffer buffer (float[] values) {
    FloatBuffer out = ByteBuffer.allocateDirect(values.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
    out.put(values).position(0);
    return out;
  }

  private final FloatBuffer square = buffer(new float[] {-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f});
  private final float[] matrix = new float[16], placed = new float[16];
  private int program;
  private boolean failed;
  private int position, coord, mvp, st, radius, soft, ring, outside, alpha;

  private boolean prepare () {
    if (program != 0) return true;
    if (failed) return false;
    int vertex = RoundVideoRecorder.loadShader(GLES20.GL_VERTEX_SHADER, VERTEX), fragment = RoundVideoRecorder.loadShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT);
    int made = GLES20.glCreateProgram();
    GLES20.glAttachShader(made, vertex);
    GLES20.glAttachShader(made, fragment);
    GLES20.glLinkProgram(made);
    int[] linked = new int[1];
    GLES20.glGetProgramiv(made, GLES20.GL_LINK_STATUS, linked, 0);
    if (vertex == 0 || fragment == 0 || linked[0] == 0) {
      Log.e(Log.TAG_ROUND, "dual round: no program");
      GLES20.glDeleteProgram(made);
      failed = true;
      return false;
    }
    position = GLES20.glGetAttribLocation(made, "aPosition");
    coord = GLES20.glGetAttribLocation(made, "aTextureCoord");
    mvp = GLES20.glGetUniformLocation(made, "uMVPMatrix");
    st = GLES20.glGetUniformLocation(made, "uSTMatrix");
    radius = GLES20.glGetUniformLocation(made, "radius");
    soft = GLES20.glGetUniformLocation(made, "soft");
    ring = GLES20.glGetUniformLocation(made, "ring");
    outside = GLES20.glGetUniformLocation(made, "outside");
    alpha = GLES20.glGetUniformLocation(made, "alpha");
    program = made;
    return true;
  }

  /**
   * @param base turns a camera's picture upright on the screen
   * @param main the same for the camera that fills the circle, steadied
   * @param side of the picture drawn, in pixels
   * @param now the moment drawn, by {@link android.os.SystemClock#uptimeMillis}; even steps of it make even motion
   */
  boolean draw (Source first, Source second, Tgx101DualLayout layout, float[] base, float[] main, float opacity, int side, long now) {
    if (!prepare()) return false;
    final long shownAt = layout.shownAt;
    final boolean swapped = layout.swapped;
    final Source big = swapped ? second : first, small = swapped ? first : second;
    final float way = Math.min(1f, (now - layout.swapAt) / (float) Tgx101DualLayout.SWAP_MS);
    final float x = layout.x, y = layout.y, r = Tgx101DualLayout.RADIUS;

    GLES20.glUseProgram(program);
    GLES20.glEnable(GLES20.GL_BLEND);
    GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);
    GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
    GLES20.glVertexAttribPointer(position, 2, GLES20.GL_FLOAT, false, 8, square);
    GLES20.glEnableVertexAttribArray(position);
    GLES20.glEnableVertexAttribArray(coord);

    final float grow = .72f; // the first part of the way the window grows over the circle, then the other camera comes up in it
    if (way < grow) {
      final float p = ease(way / grow);
      picture(small, main, 1f, FULL, 0f, 1f, opacity, side);
      place(base, x * (1f - p), y * (1f - p), r + (FULL - r) * p);
      picture(big, placed, r + (FULL - r) * p, 1f, RING * (1f - p), 0f, opacity, side);
    } else {
      picture(big, main, 1f, FULL, 0f, 1f, opacity, side);
      if (shownAt != 0) {
        final float shown = Math.min(1f, Math.max(0, now - shownAt) / (float) Tgx101DualLayout.SHOW_MS);
        final float s = Math.min(ease(shown), way < 1f ? ease((way - grow) / (1f - grow)) : 1f);
        if (s > 0f) {
          place(base, x, y, r * s);
          picture(small, placed, r * s, 1f, RING, 0f, opacity, side);
        }
      }
    }

    GLES20.glDisableVertexAttribArray(position);
    GLES20.glDisableVertexAttribArray(coord);
    GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, 0);
    GLES20.glDisable(GLES20.GL_BLEND);
    GLES20.glUseProgram(0);
    return true;
  }

  private static float ease (float f) {
    f = Math.max(0f, Math.min(1f, f));
    return f * f * (3f - 2f * f);
  }

  private void place (float[] base, float x, float y, float scale) {
    Matrix.setIdentityM(matrix, 0);
    Matrix.translateM(matrix, 0, x, y, 0f);
    Matrix.scaleM(matrix, 0, scale, scale, 1f);
    Matrix.multiplyMM(placed, 0, matrix, 0, base, 0);
  }

  private void picture (Source source, float[] where, float scale, float circle, float edge, float around, float opacity, int side) {
    GLES20.glVertexAttribPointer(coord, 2, GLES20.GL_FLOAT, false, 8, source.crop);
    GLES20.glUniformMatrix4fv(mvp, 1, false, where, 0);
    GLES20.glUniformMatrix4fv(st, 1, false, source.matrix, 0);
    GLES20.glUniform1f(radius, circle);
    GLES20.glUniform1f(soft, 3f / Math.max(1f, side * scale));
    GLES20.glUniform1f(ring, edge);
    GLES20.glUniform1f(outside, around);
    GLES20.glUniform1f(alpha, opacity);
    GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, source.texture);
    GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
  }
}
