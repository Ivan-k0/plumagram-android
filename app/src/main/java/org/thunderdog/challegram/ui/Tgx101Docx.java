package org.thunderdog.challegram.ui;

import android.util.Base64;
import android.util.Xml;

import org.xmlpull.v1.XmlPullParser;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * TGx101 (user 2026-12-10, screenshots «Сухань податки.docx» ours vs the system viewer: «мы не можем примерно в таком же
 * виде это показывать… если есть цветное — должно быть цветное, если жирное — жирное»): a Word file as a page — runs keep
 * bold, italic, underline, strike, colour, highlight, size and font kind; paragraphs keep alignment, indents, spacing, the
 * spaces and tabs that line things up, and list numbers; tables and pictures stay where they are. The page has the
 * document's own width and is fitted to the screen, pinch zooms in. Only document.xml, styles.xml, numbering.xml and the
 * pictures are read; headers, footers and comments are left out.
 */
public final class Tgx101Docx {
  private Tgx101Docx () { }

  public static final class Result {
    public final String html, text;
    public final int pageWidthPx;
    Result (String html, String text, int pageWidthPx) { this.html = html; this.text = text; this.pageWidthPx = pageWidthPx; }
  }

  /** run properties, as found in the file (null — not set) */
  private static final class RPr {
    Boolean b, i, strike, caps, vanish;
    String u, color, highlight, fill, font, vertAlign;
    Integer sz;

    void apply (RPr o) {
      if (o == null) return;
      if (o.b != null) b = o.b;
      if (o.i != null) i = o.i;
      if (o.strike != null) strike = o.strike;
      if (o.caps != null) caps = o.caps;
      if (o.vanish != null) vanish = o.vanish;
      if (o.u != null) u = o.u;
      if (o.color != null) color = o.color;
      if (o.highlight != null) highlight = o.highlight;
      if (o.fill != null) fill = o.fill;
      if (o.font != null) font = o.font;
      if (o.vertAlign != null) vertAlign = o.vertAlign;
      if (o.sz != null) sz = o.sz;
    }

    RPr copy () { RPr r = new RPr(); r.apply(this); return r; }
  }

  /** paragraph properties (twips) */
  private static final class PPr {
    String jc, fill;
    Integer before, after, line, left, right, firstLine, hanging;
    Boolean lineAuto;
    String numId; Integer ilvl;
    String style;

    void apply (PPr o) {
      if (o == null) return;
      if (o.jc != null) jc = o.jc;
      if (o.fill != null) fill = o.fill;
      if (o.before != null) before = o.before;
      if (o.after != null) after = o.after;
      if (o.line != null) { line = o.line; lineAuto = o.lineAuto; }
      if (o.left != null) left = o.left;
      if (o.right != null) right = o.right;
      if (o.firstLine != null) { firstLine = o.firstLine; hanging = null; }
      if (o.hanging != null) { hanging = o.hanging; firstLine = null; }
      if (o.numId != null) numId = o.numId;
      if (o.ilvl != null) ilvl = o.ilvl;
    }
  }

  private static final class Style {
    String basedOn;
    PPr p; RPr r;
    boolean tableBorders;
  }

  private static final class Lvl {
    int start = 1;
    String fmt = "decimal", text = "%1.";
    PPr p;
    RPr r;
  }

  // ---- reading ----

  private final Map<String, Style> styles = new HashMap<>();
  private final PPr defaultP = new PPr();
  private final RPr defaultR = new RPr();
  private String defaultParagraphStyle;
  private final Map<String, Map<Integer, Lvl>> abstractNums = new HashMap<>();
  private final Map<String, String> numToAbstract = new HashMap<>();
  private final Map<String, Map<Integer, Integer>> lvlOverrides = new HashMap<>();
  private final Map<String, int[]> counters = new HashMap<>();
  private final Map<String, String> rels = new HashMap<>();
  private ZipFile zip;
  private int pageW = 11906, marL = 1440, marR = 1440;
  private boolean dark;
  private int textColor = 0xff000000, linkColor = 0xff3a7bd5;

  /** @param dark the theme is dark: «auto» text takes {@code textColor} and very dark explicit colours do too */
  public static Result read (String path, boolean dark, int textColor, int linkColor) throws Exception {
    Tgx101Docx d = new Tgx101Docx();
    d.dark = dark;
    d.textColor = textColor;
    d.linkColor = linkColor;
    try (ZipFile zip = new ZipFile(path)) {
      d.zip = zip;
      return d.convert();
    }
  }

  private XmlPullParser open (String name) throws Exception {
    ZipEntry e = zip.getEntry(name);
    if (e == null) return null;
    XmlPullParser p = Xml.newPullParser();
    p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false);
    p.setInput(zip.getInputStream(e), "UTF-8");
    return p;
  }

  private static String a (XmlPullParser p, String name) {
    return p.getAttributeValue(null, name);
  }

  private static Integer ai (XmlPullParser p, String name) {
    String v = a(p, name);
    if (v == null) return null;
    try {
      return (int) Math.round(Double.parseDouble(v));
    } catch (NumberFormatException e) {
      return null;
    }
  }

  private static boolean on (XmlPullParser p) {
    String v = a(p, "w:val");
    return v == null || !(v.equals("0") || v.equals("false") || v.equals("off") || v.equals("none"));
  }

  /** reads one rPr child at the parser's START_TAG into {@code r}; false — not a run property */
  private static boolean readRunProp (XmlPullParser p, String n, RPr r) {
    switch (n) {
      case "w:b": r.b = on(p); return true;
      case "w:i": r.i = on(p); return true;
      case "w:strike": case "w:dstrike": r.strike = on(p); return true;
      case "w:caps": r.caps = on(p); return true;
      case "w:vanish": r.vanish = on(p); return true;
      case "w:u": r.u = a(p, "w:val"); if (r.u == null) r.u = "single"; return true;
      case "w:color": r.color = a(p, "w:val"); return true;
      case "w:highlight": r.highlight = a(p, "w:val"); return true;
      case "w:shd": { String f = a(p, "w:fill"); if (f != null) r.fill = f; return true; }
      case "w:sz": r.sz = ai(p, "w:val"); return true;
      case "w:vertAlign": r.vertAlign = a(p, "w:val"); return true;
      case "w:rFonts": { String f = a(p, "w:ascii"); if (f == null) f = a(p, "w:hAnsi"); if (f == null) f = a(p, "w:cs"); if (f != null) r.font = f; return true; }
    }
    return false;
  }

  private static boolean readParaProp (XmlPullParser p, String n, PPr pp) {
    switch (n) {
      case "w:jc": pp.jc = a(p, "w:val"); return true;
      case "w:spacing": {
        Integer b = ai(p, "w:before"), af = ai(p, "w:after"), l = ai(p, "w:line");
        if (b != null) pp.before = b;
        if (af != null) pp.after = af;
        if ("1".equals(a(p, "w:beforeAutospacing"))) pp.before = 280;
        if ("1".equals(a(p, "w:afterAutospacing"))) pp.after = 280;
        if (l != null) { pp.line = l; String rule = a(p, "w:lineRule"); pp.lineAuto = rule == null || rule.equals("auto"); }
        return true;
      }
      case "w:ind": {
        Integer l = ai(p, "w:left"); if (l == null) l = ai(p, "w:start");
        Integer r = ai(p, "w:right"); if (r == null) r = ai(p, "w:end");
        Integer f = ai(p, "w:firstLine"), h = ai(p, "w:hanging");
        if (l != null) pp.left = l;
        if (r != null) pp.right = r;
        if (f != null) { pp.firstLine = f; pp.hanging = null; }
        if (h != null) { pp.hanging = h; pp.firstLine = null; }
        return true;
      }
      case "w:shd": { String f = a(p, "w:fill"); if (f != null) pp.fill = f; return true; }
      case "w:pStyle": pp.style = a(p, "w:val"); return true;
      case "w:numId": pp.numId = a(p, "w:val"); return true;
      case "w:ilvl": pp.ilvl = ai(p, "w:val"); return true;
    }
    return false;
  }

  private void readStyles () throws Exception {
    XmlPullParser p = open("word/styles.xml");
    if (p == null) return;
    Style cur = null;
    String section = null; // "pPrDefault", "rPrDefault", "pPr", "rPr", "tblBorders"
    for (int ev = p.getEventType(); ev != XmlPullParser.END_DOCUMENT; ev = p.next()) {
      String n = p.getName();
      if (ev == XmlPullParser.START_TAG) {
        if (n.equals("w:style")) {
          cur = new Style();
          cur.p = new PPr();
          cur.r = new RPr();
          String id = a(p, "w:styleId");
          if (id != null) styles.put(id, cur);
          if ("paragraph".equals(a(p, "w:type")) && "1".equals(a(p, "w:default"))) defaultParagraphStyle = id;
        } else if (n.equals("w:pPrDefault") || n.equals("w:rPrDefault")) {
          section = n.substring(2);
        } else if (n.equals("w:basedOn") && cur != null) {
          cur.basedOn = a(p, "w:val");
        } else if (n.equals("w:tblBorders") && cur != null) {
          section = "tblBorders";
        } else if ("tblBorders".equals(section) && cur != null && n.startsWith("w:") && !"nil".equals(a(p, "w:val")) && !"none".equals(a(p, "w:val"))) {
          cur.tableBorders = true;
        } else if (n.equals("w:tblStylePr")) {
          section = "skip";
        } else if (!"skip".equals(section)) {
          if ("pPrDefault".equals(section)) readParaProp(p, n, defaultP);
          else if ("rPrDefault".equals(section)) readRunProp(p, n, defaultR);
          else if (cur != null) {
            if (!readRunProp(p, n, cur.r)) readParaProp(p, n, cur.p);
          }
        }
      } else if (ev == XmlPullParser.END_TAG) {
        if (n.equals("w:style")) { cur = null; section = null; }
        else if (n.equals("w:pPrDefault") || n.equals("w:rPrDefault") || n.equals("w:tblBorders") || n.equals("w:tblStylePr")) section = null;
      }
    }
  }

  private void styleChain (String id, PPr pOut, RPr rOut, int depth) {
    Style s = id != null ? styles.get(id) : null;
    if (s == null || depth > 20) return;
    styleChain(s.basedOn, pOut, rOut, depth + 1);
    if (pOut != null) pOut.apply(s.p);
    if (rOut != null) rOut.apply(s.r);
  }

  private boolean styleHasBorders (String id) {
    for (int d = 0; id != null && d < 20; d++) {
      Style s = styles.get(id);
      if (s == null) return false;
      if (s.tableBorders) return true;
      id = s.basedOn;
    }
    return false;
  }

  private void readNumbering () throws Exception {
    XmlPullParser p = open("word/numbering.xml");
    if (p == null) return;
    Map<Integer, Lvl> curAbs = null;
    Lvl lvl = null;
    String curNum = null;
    Integer overrideLvl = null;
    boolean inP = false, inR = false;
    for (int ev = p.getEventType(); ev != XmlPullParser.END_DOCUMENT; ev = p.next()) {
      String n = p.getName();
      if (ev == XmlPullParser.START_TAG) {
        switch (n) {
          case "w:abstractNum": curAbs = new HashMap<>(); abstractNums.put(a(p, "w:abstractNumId"), curAbs); break;
          case "w:lvl": if (curAbs != null) { lvl = new Lvl(); Integer i = ai(p, "w:ilvl"); curAbs.put(i != null ? i : 0, lvl); } break;
          case "w:start": { Integer v = ai(p, "w:val"); if (lvl != null && v != null) lvl.start = v; break; }
          case "w:numFmt": if (lvl != null && a(p, "w:val") != null) lvl.fmt = a(p, "w:val"); break;
          case "w:lvlText": if (lvl != null) lvl.text = a(p, "w:val") != null ? a(p, "w:val") : ""; break;
          case "w:pPr": inP = true; if (lvl != null) lvl.p = new PPr(); break;
          case "w:rPr": inR = true; if (lvl != null) lvl.r = new RPr(); break;
          case "w:num": curNum = a(p, "w:numId"); break;
          case "w:abstractNumId": if (curNum != null && curAbs == null) numToAbstract.put(curNum, a(p, "w:val")); break;
          case "w:lvlOverride": overrideLvl = ai(p, "w:ilvl"); break;
          case "w:startOverride": {
            Integer v = ai(p, "w:val");
            if (curNum != null && overrideLvl != null && v != null) {
              Map<Integer, Integer> m = lvlOverrides.get(curNum);
              if (m == null) lvlOverrides.put(curNum, m = new HashMap<>());
              m.put(overrideLvl, v);
            }
            break;
          }
          default:
            if (lvl != null && inP && lvl.p != null) readParaProp(p, n, lvl.p);
            else if (lvl != null && inR && lvl.r != null) readRunProp(p, n, lvl.r);
        }
      } else if (ev == XmlPullParser.END_TAG) {
        switch (n) {
          case "w:abstractNum": curAbs = null; break;
          case "w:lvl": lvl = null; break;
          case "w:pPr": inP = false; break;
          case "w:rPr": inR = false; break;
          case "w:num": curNum = null; break;
          case "w:lvlOverride": overrideLvl = null; break;
        }
      }
    }
  }

  private void readRels () throws Exception {
    XmlPullParser p = open("word/_rels/document.xml.rels");
    if (p == null) return;
    for (int ev = p.getEventType(); ev != XmlPullParser.END_DOCUMENT; ev = p.next()) {
      if (ev == XmlPullParser.START_TAG && "Relationship".equals(p.getName())) {
        String id = a(p, "Id"), target = a(p, "Target");
        if (id != null && target != null) rels.put(id, target);
      }
    }
  }

  private Lvl lvlFor (String numId, int ilvl) {
    String abs = numToAbstract.get(numId);
    Map<Integer, Lvl> m = abs != null ? abstractNums.get(abs) : null;
    return m != null ? m.get(ilvl) : null;
  }

  /** the list label of a numbered paragraph, the counters moved on */
  private String numberLabel (String numId, int ilvl) {
    Lvl lvl = lvlFor(numId, ilvl);
    if (lvl == null || "0".equals(numId)) return null;
    String abs = numToAbstract.get(numId);
    int[] c = counters.get(abs);
    if (c == null) {
      counters.put(abs, c = new int[9]);
      java.util.Arrays.fill(c, Integer.MIN_VALUE);
    }
    if (ilvl < 0 || ilvl > 8) return null;
    Map<Integer, Integer> ov = lvlOverrides.get(numId);
    if (c[ilvl] == Integer.MIN_VALUE) {
      c[ilvl] = (ov != null && ov.containsKey(ilvl) ? ov.get(ilvl) : lvl.start);
    } else {
      c[ilvl]++;
    }
    for (int i = ilvl + 1; i < 9; i++) c[i] = Integer.MIN_VALUE;
    if ("bullet".equals(lvl.fmt)) {
      String t = lvl.text;
      if (t == null || t.isEmpty() || t.charAt(0) >= 0xF000) return "•"; // Symbol / Wingdings private-use bullets
      return t;
    }
    if ("none".equals(lvl.fmt)) return "";
    String out = lvl.text;
    for (int i = 0; i <= ilvl; i++) {
      Lvl l = lvlFor(numId, i);
      int value = c[i] == Integer.MIN_VALUE ? (l != null ? l.start : 1) : c[i];
      out = out.replace("%" + (i + 1), format(value, l != null ? l.fmt : "decimal"));
    }
    return out;
  }

  private static String format (int v, String fmt) {
    switch (fmt) {
      case "lowerLetter": return letters(v).toLowerCase(Locale.ROOT);
      case "upperLetter": return letters(v);
      case "lowerRoman": return roman(v).toLowerCase(Locale.ROOT);
      case "upperRoman": return roman(v);
      case "decimalZero": return v < 10 ? "0" + v : String.valueOf(v);
      default: return String.valueOf(v);
    }
  }

  private static String letters (int v) {
    if (v <= 0) return String.valueOf(v);
    char ch = (char) ('A' + (v - 1) % 26);
    StringBuilder b = new StringBuilder();
    for (int i = 0; i <= (v - 1) / 26; i++) b.append(ch);
    return b.toString();
  }

  private static String roman (int v) {
    if (v <= 0 || v >= 4000) return String.valueOf(v);
    int[] n = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
    String[] s = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
    StringBuilder b = new StringBuilder();
    for (int i = 0; i < n.length; i++) while (v >= n[i]) { b.append(s[i]); v -= n[i]; }
    return b.toString();
  }

  // ---- writing ----

  private final StringBuilder html = new StringBuilder();
  private final StringBuilder text = new StringBuilder();

  private static void esc (StringBuilder b, String s) {
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      switch (c) {
        case '<': b.append("&lt;"); break;
        case '>': b.append("&gt;"); break;
        case '&': b.append("&amp;"); break;
        case '"': b.append("&quot;"); break;
        default: b.append(c);
      }
    }
  }

  private static String pt (int twips) {
    return String.format(Locale.US, "%.1fpt", twips / 20f);
  }

  private String cssColor (String hex, boolean forText) {
    if (hex == null || hex.equalsIgnoreCase("auto") || hex.length() != 6) return null;
    int c;
    try {
      c = Integer.parseInt(hex, 16);
    } catch (NumberFormatException e) {
      return null;
    }
    if (forText && dark) {
      int r = (c >> 16) & 0xff, g = (c >> 8) & 0xff, b = c & 0xff;
      if (0.299 * r + 0.587 * g + 0.114 * b < 90) return null; // near-black text on a dark page: the theme's text colour
    }
    if (!forText && c == 0xffffff) return null; // white shading on white paper: nothing
    return "#" + hex;
  }

  private static String highlightColor (String name) {
    if (name == null) return null;
    switch (name) {
      case "yellow": return "#ffff00";
      case "green": return "#00ff00";
      case "cyan": return "#00ffff";
      case "magenta": return "#ff00ff";
      case "blue": return "#0000ff";
      case "red": return "#ff0000";
      case "darkBlue": return "#000080";
      case "darkCyan": return "#008080";
      case "darkGreen": return "#008000";
      case "darkMagenta": return "#800080";
      case "darkRed": return "#800000";
      case "darkYellow": return "#808000";
      case "darkGray": return "#808080";
      case "lightGray": return "#c0c0c0";
      case "black": return "#000000";
    }
    return null;
  }

  private static String fontFamily (String font) {
    if (font == null) return null;
    String f = font.toLowerCase(Locale.ROOT);
    if (f.contains("courier") || f.contains("consolas") || f.contains("mono") || f.contains("lucida console")) return "monospace";
    if (f.contains("times") || f.contains("georgia") || f.contains("cambria") || f.contains("garamond") || f.contains("book") || f.contains("serif") && !f.contains("sans")) return "serif";
    return "sans-serif";
  }

  private int baseSize = 22; // half-points

  private String runCss (RPr r) {
    StringBuilder s = new StringBuilder();
    if (Boolean.TRUE.equals(r.b)) s.append("font-weight:bold;");
    if (Boolean.TRUE.equals(r.i)) s.append("font-style:italic;");
    boolean u = r.u != null && !r.u.equals("none");
    boolean st = Boolean.TRUE.equals(r.strike);
    if (u || st) s.append("text-decoration:").append(u ? "underline " : "").append(st ? "line-through" : "").append(';');
    if (Boolean.TRUE.equals(r.caps)) s.append("text-transform:uppercase;");
    String c = cssColor(r.color, true);
    if (c != null) s.append("color:").append(c).append(';');
    String bg = highlightColor(r.highlight);
    if (bg == null) bg = cssColor(r.fill, false);
    if (bg != null) s.append("background:").append(bg).append(';');
    if (r.sz != null && r.sz != baseSize) s.append(String.format(Locale.US, "font-size:%.1fpt;", r.sz / 2f));
    String ff = fontFamily(r.font);
    if (ff != null && !ff.equals(fontFamily(defaultR.font))) s.append("font-family:").append(ff).append(';');
    if ("superscript".equals(r.vertAlign)) s.append("vertical-align:super;font-size:smaller;");
    else if ("subscript".equals(r.vertAlign)) s.append("vertical-align:sub;font-size:smaller;");
    return s.toString();
  }

  private String paraCss (PPr p, boolean inCell) {
    StringBuilder s = new StringBuilder();
    if (p.jc != null) {
      switch (p.jc) {
        case "center": s.append("text-align:center;"); break;
        case "right": case "end": s.append("text-align:right;"); break;
        case "both": case "distribute": s.append("text-align:justify;"); break;
      }
    }
    int before = p.before != null ? p.before : 0, after = p.after != null ? p.after : 0;
    if (before != 0) s.append("margin-top:").append(pt(before)).append(';');
    s.append("margin-bottom:").append(pt(after)).append(';');
    if (p.line != null && p.line > 0) {
      if (!Boolean.FALSE.equals(p.lineAuto)) s.append(String.format(Locale.US, "line-height:%.2f;", Math.max(1f, p.line / 240f) * 1.15f));
      else s.append("line-height:").append(pt(p.line)).append(';');
    }
    if (p.left != null && p.left != 0) s.append("margin-left:").append(pt(p.left)).append(';');
    if (p.right != null && p.right != 0) s.append("margin-right:").append(pt(p.right)).append(';');
    if (p.firstLine != null && p.firstLine != 0) s.append("text-indent:").append(pt(p.firstLine)).append(';');
    if (p.hanging != null && p.hanging != 0) s.append("text-indent:-").append(pt(p.hanging)).append(';');
    String bg = cssColor(p.fill, false);
    if (bg != null) s.append("background:").append(bg).append(';');
    return s.toString();
  }

  private Result convert () throws Exception {
    readStyles();
    readNumbering();
    readRels();
    if (defaultR.sz != null) baseSize = defaultR.sz;
    XmlPullParser p = open("word/document.xml");
    if (p == null) throw new java.io.IOException("not a Word document");

    // first pass is the same pass: sectPr comes at the end, the page width is applied through the viewport afterwards
    StringBuilder body = html;
    ArrayList<Boolean> tableBorders = new ArrayList<>();
    PPr para = null;
    RPr paraMark = null; // the paragraph's own run defaults (style chain)
    RPr run = null;
    StringBuilder paraHtml = null;
    boolean inPPr = false, inRPr = false, inRunRPr = false, inT = false, inSect = false, inInstr = false, inTblPr = false, inTcPr = false;
    boolean inPPrRPr = false;
    int fieldDepth = 0; // inside a field's instruction part (between begin and separate)
    boolean paraHasText = false;
    int tcSpan = 1; String tcFill = null; String vMerge = null; Integer tcW = null;
    String tblStyle = null; boolean tblOwnBorders = false;
    String linkOpen = null;
    String imgId = null; long imgCx = 0, imgCy = 0;

    for (int ev = p.getEventType(); ev != XmlPullParser.END_DOCUMENT; ev = p.next()) {
      String n = p.getName();
      if (ev == XmlPullParser.START_TAG) {
        if (inSect) {
          if (n.equals("w:pgSz")) { Integer w = ai(p, "w:w"); if (w != null) pageW = w; }
          else if (n.equals("w:pgMar")) { Integer l = ai(p, "w:left"), r = ai(p, "w:right"); if (l != null) marL = l; if (r != null) marR = r; }
          continue;
        }
        switch (n) {
          case "w:sectPr": if (para == null) inSect = true; break;
          case "w:tbl": tblStyle = null; tblOwnBorders = false; tableBorders.add(false); break;
          case "w:tblPr": inTblPr = true; break;
          case "w:tblStyle": if (inTblPr) tblStyle = a(p, "w:val"); break;
          case "w:tblBorders": break;
          case "w:top": case "w:bottom": case "w:left": case "w:right": case "w:insideH": case "w:insideV": case "w:start": case "w:end":
            if (inTblPr && !"nil".equals(a(p, "w:val")) && !"none".equals(a(p, "w:val"))) tblOwnBorders = true;
            break;
          case "w:tblGrid":
            if (!tableBorders.isEmpty()) {
              boolean borders = tblOwnBorders || styleHasBorders(tblStyle);
              tableBorders.set(tableBorders.size() - 1, borders);
              body.append("<table class=\"").append(borders ? "b" : "n").append("\">");
            }
            break;
          case "w:tr": body.append("<tr>"); break;
          case "w:tc": tcSpan = 1; tcFill = null; vMerge = null; tcW = null; break;
          case "w:tcPr": inTcPr = true; break;
          case "w:gridSpan": if (inTcPr) { Integer v = ai(p, "w:val"); if (v != null) tcSpan = v; } break;
          case "w:vMerge": if (inTcPr) { String v = a(p, "w:val"); vMerge = v == null ? "continue" : v; } break;
          case "w:tcW": if (inTcPr && "dxa".equals(a(p, "w:type"))) tcW = ai(p, "w:w"); break;
          case "w:p":
            if (inTcPr) break;
            para = new PPr();
            paraHtml = new StringBuilder();
            paraHasText = false;
            break;
          case "w:pPr": inPPr = true; break;
          case "w:rPr":
            if (inPPr) inPPrRPr = true;
            else if (run != null) inRunRPr = true;
            break;
          case "w:r": {
            if (para == null) break;
            if (paraMark == null) paraMark = resolveParaRun(para);
            run = paraMark.copy();
            break;
          }
          case "w:hyperlink": {
            if (paraHtml == null) break;
            linkOpen = "<span class=\"l\">";
            paraHtml.append(linkOpen);
            break;
          }
          case "w:t": case "w:delText": inT = n.equals("w:t"); break;
          case "w:instrText": inInstr = true; break;
          case "w:fldChar": {
            String t = a(p, "w:fldCharType");
            if ("begin".equals(t)) fieldDepth++;
            else if ("separate".equals(t) || "end".equals(t)) fieldDepth = Math.max(0, fieldDepth - ("separate".equals(t) ? 1 : 0));
            break;
          }
          case "w:tab":
            if (run != null && !inPPr && paraHtml != null) { appendRun(paraHtml, run, "\t"); paraHasText = true; }
            break;
          case "w:br": case "w:cr":
            if (run != null && paraHtml != null) { paraHtml.append("<br>"); text.append('\n'); }
            break;
          case "w:noBreakHyphen": if (run != null && paraHtml != null) appendRun(paraHtml, run, "‑"); break;
          case "w:sym": if (run != null && paraHtml != null) appendRun(paraHtml, run, "•"); break;
          case "wp:extent": { String cx = a(p, "cx"), cy = a(p, "cy"); try { imgCx = Long.parseLong(cx); imgCy = Long.parseLong(cy); } catch (Exception ignored) { } break; }
          case "a:blip": imgId = a(p, "r:embed"); break;
          default:
            if (inPPr && para != null && !inPPrRPr) readParaProp(p, n, para);
            else if (inRunRPr && run != null) {
              if (n.equals("w:rStyle")) { RPr st = new RPr(); styleChain(a(p, "w:val"), null, st, 0); run.apply(st); }
              else readRunProp(p, n, run);
            }
        }
      } else if (ev == XmlPullParser.END_TAG) {
        if (inSect) { if (n.equals("w:sectPr")) inSect = false; continue; }
        switch (n) {
          case "w:tblPr": inTblPr = false; break;
          case "w:tcPr": {
            inTcPr = false;
            if ("continue".equals(vMerge)) { body.append("<td class=\"m\"").append(tcSpan > 1 ? " colspan=\"" + tcSpan + "\"" : "").append(">"); }
            else {
              body.append("<td");
              if (tcSpan > 1) body.append(" colspan=\"").append(tcSpan).append('"');
              StringBuilder st = new StringBuilder();
              String bg = cssColor(tcFill, false);
              if (bg != null) st.append("background:").append(bg).append(';');
              if (tcW != null && tcW > 0) st.append("width:").append(pt(tcW)).append(';');
              if (st.length() > 0) body.append(" style=\"").append(st).append('"');
              body.append('>');
            }
            break;
          }
          case "w:tc": body.append("</td>"); text.append('\t'); break;
          case "w:tr": body.append("</tr>"); break;
          case "w:tbl": body.append("</table>"); if (!tableBorders.isEmpty()) tableBorders.remove(tableBorders.size() - 1); break;
          case "w:pPr":
            inPPr = false;
            if (para != null) {
              PPr resolved = new PPr();
              resolved.apply(defaultP);
              styleChain(para.style != null ? para.style : defaultParagraphStyle, resolved, null, 0);
              if (resolved.numId != null && para.numId == null) { para.numId = resolved.numId; if (para.ilvl == null) para.ilvl = resolved.ilvl; }
              if (para.numId != null) {
                Lvl lvl = lvlFor(para.numId, para.ilvl != null ? para.ilvl : 0);
                if (lvl != null) resolved.apply(lvl.p);
              }
              PPr own = para;
              resolved.apply(own);
              resolved.style = own.style;
              resolved.numId = own.numId;
              resolved.ilvl = own.ilvl;
              para = resolved;
              paraMark = resolveParaRun(para);
            }
            break;
          case "w:rPr": if (inPPrRPr) inPPrRPr = false; else inRunRPr = false; break;
          case "w:r": run = null; break;
          case "w:t": case "w:delText": inT = false; break;
          case "w:instrText": inInstr = false; break;
          case "w:hyperlink": if (linkOpen != null && paraHtml != null) { paraHtml.append("</span>"); linkOpen = null; } break;
          case "w:drawing": case "w:pict":
            if (imgId != null && paraHtml != null) appendImage(paraHtml, imgId, imgCx, imgCy);
            imgId = null; imgCx = imgCy = 0;
            paraHasText = true;
            break;
          case "w:p": {
            if (para == null || paraHtml == null) break;
            if (paraMark == null) { PPr resolved = new PPr(); resolved.apply(defaultP); styleChain(defaultParagraphStyle, resolved, null, 0); para = resolved; paraMark = resolveParaRun(para); }
            body.append("<p style=\"").append(paraCss(para, false)).append("\">");
            if (para.numId != null) {
              String label = numberLabel(para.numId, para.ilvl != null ? para.ilvl : 0);
              if (label != null && !label.isEmpty()) {
                Lvl lvl = lvlFor(para.numId, para.ilvl != null ? para.ilvl : 0);
                RPr lr = paraMark.copy();
                if (lvl != null) lr.apply(lvl.r);
                String css = runCss(lr);
                body.append("<span class=\"n\"").append(css.isEmpty() ? "" : " style=\"" + css + "\"").append('>');
                esc(body, label);
                body.append("</span>");
                text.append(label).append(' ');
              }
            }
            body.append(paraHtml);
            if (!paraHasText) body.append("<br>");
            body.append("</p>");
            text.append('\n');
            para = null;
            paraMark = null;
            paraHtml = null;
            break;
          }
        }
      } else if (ev == XmlPullParser.TEXT) {
        if (inT && run != null && paraHtml != null && fieldDepth == 0 && !Boolean.TRUE.equals(run.vanish)) {
          String t = p.getText();
          appendRun(paraHtml, run, t);
          text.append(t);
          if (!t.isEmpty()) paraHasText = true;
        }
      }
      if (ev == XmlPullParser.START_TAG && "w:shd".equals(n) && inTcPr) tcFill = a(p, "w:fill");
    }

    int pageWidthPt = Math.round(pageW / 20f);
    int pagePx = Math.round(pageWidthPt * 4f / 3f);
    String ff = fontFamily(defaultR.font);
    if (ff == null) ff = "sans-serif";
    String txt = String.format("#%06x", textColor & 0xffffff);
    String link = String.format("#%06x", linkColor & 0xffffff);
    StringBuilder out = new StringBuilder(html.length() + 1024);
    out.append("<!DOCTYPE html><html><head><meta charset=\"utf-8\">")
      .append("<meta name=\"viewport\" content=\"width=").append(pagePx).append(", user-scalable=yes\">")
      .append("<style>")
      .append("html,body{margin:0;background:transparent;}")
      .append("body{padding:").append(pt(Math.min(marL, 720))).append(' ').append(pt(Math.min(marR, 720))).append(";color:").append(txt)
      .append(";font-family:").append(ff).append(";font-size:").append(String.format(Locale.US, "%.1fpt", baseSize / 2f))
      .append(";line-height:1.15;white-space:pre-wrap;word-wrap:break-word;tab-size:4;-webkit-text-size-adjust:none;}")
      .append("p{margin:0;}")
      .append("table{border-collapse:collapse;white-space:pre-wrap;margin:2pt 0;}")
      .append("table.b td{border:0.75pt solid ").append(dark ? "#666" : "#000").append(";}")
      .append("td{padding:0 5.4pt;vertical-align:top;}")
      .append("td.m{border-top:none !important;}")
      .append("span.n{display:inline-block;min-width:18pt;text-indent:0;}")
      .append(".l{color:").append(link).append(";text-decoration:underline;}")
      .append("img{max-width:100%;height:auto;}")
      .append("</style></head><body>");
    out.append(html);
    out.append("</body></html>");
    return new Result(out.toString(), text.toString(), pagePx + 0);
  }

  private RPr resolveParaRun (PPr para) {
    RPr r = new RPr();
    r.apply(defaultR);
    styleChain(para.style != null ? para.style : defaultParagraphStyle, null, r, 0);
    return r;
  }

  private void appendRun (StringBuilder b, RPr r, String t) {
    if (Boolean.TRUE.equals(r.vanish)) return;
    String css = runCss(r);
    if (css.isEmpty()) {
      esc(b, t);
    } else {
      b.append("<span style=\"").append(css).append("\">");
      esc(b, t);
      b.append("</span>");
    }
  }

  private void appendImage (StringBuilder b, String id, long cx, long cy) {
    String target = rels.get(id);
    if (target == null) return;
    String name = target.startsWith("/") ? target.substring(1) : "word/" + target;
    ZipEntry e = zip.getEntry(name);
    if (e == null || e.getSize() > 8 * 1024 * 1024) return;
    String lower = name.toLowerCase(Locale.ROOT);
    String mime = lower.endsWith(".png") ? "image/png" : lower.endsWith(".gif") ? "image/gif" : lower.endsWith(".jpg") || lower.endsWith(".jpeg") ? "image/jpeg" : lower.endsWith(".bmp") ? "image/bmp" : lower.endsWith(".webp") ? "image/webp" : null;
    if (mime == null) return; // emf / wmf: the browser cannot draw them
    try (InputStream in = zip.getInputStream(e)) {
      ByteArrayOutputStream bytes = new ByteArrayOutputStream();
      byte[] buf = new byte[16384];
      int k;
      while ((k = in.read(buf)) > 0) bytes.write(buf, 0, k);
      b.append("<img src=\"data:").append(mime).append(";base64,").append(Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP)).append('"');
      if (cx > 0) b.append(String.format(Locale.US, " style=\"width:%.1fpt\"", cx / 12700f));
      b.append('>');
    } catch (Throwable ignored) { }
  }
}
