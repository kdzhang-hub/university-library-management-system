package org.university.library.utils;

import java.security.SecureRandom;

/**
 * 验证码工具类 — 生成4位纯文本验证码。
 * 不依赖 java.awt / javax.imageio，兼容所有 JDK 环境。
 * 前端自行将验证码文本渲染为图片或直接展示。
 */
public final class CaptchaUtil {
    private CaptchaUtil() {
    }

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int LENGTH = 4;

    /**
     * 生成验证码，返回 {code, svgDataUrl}。
     * svgDataUrl 是一个内联的 SVG 图片 data URL，可直接用于 &lt;img src="..." /&gt;。
     */
    public static CaptchaResult generate() {
        StringBuilder code = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) {
            code.append(CHARS.charAt(RANDOM.nextInt(CHARS.length())));
        }
        String codeStr = code.toString();
        String svg = buildSvg(codeStr);
        String base64 = java.util.Base64.getEncoder().encodeToString(svg.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return new CaptchaResult(codeStr, "data:image/svg+xml;base64," + base64);
    }

    private static String buildSvg(String code) {
        StringBuilder sb = new StringBuilder(512);
        sb.append("<svg xmlns='http://www.w3.org/2000/svg' width='120' height='46'>");
        // 背景
        sb.append("<rect width='120' height='46' fill='#f0f2f5' rx='4'/>");
        // 干扰线
        for (int i = 0; i < 4; i++) {
            int x1 = RANDOM.nextInt(120), y1 = RANDOM.nextInt(46);
            int x2 = RANDOM.nextInt(120), y2 = RANDOM.nextInt(46);
            int r = 150 + RANDOM.nextInt(105);
            int g = 150 + RANDOM.nextInt(105);
            int b = 150 + RANDOM.nextInt(105);
            sb.append("<line x1='").append(x1).append("' y1='").append(y1)
              .append("' x2='").append(x2).append("' y2='").append(y2)
              .append("' stroke='rgb(").append(r).append(',').append(g).append(',').append(b)
              .append(")' stroke-width='1'/>");
        }
        // 文字
        for (int i = 0; i < code.length(); i++) {
            int r = 20 + RANDOM.nextInt(80);
            int g = 40 + RANDOM.nextInt(100);
            int b = 100 + RANDOM.nextInt(80);
            int x = 18 + i * 26 + RANDOM.nextInt(6);
            int y = 30 + RANDOM.nextInt(8);
            int angle = RANDOM.nextInt(30) - 15;
            sb.append("<text x='").append(x).append("' y='").append(y)
              .append("' fill='rgb(").append(r).append(',').append(g).append(',').append(b)
              .append(")' font-size='22' font-family='Arial,sans-serif' font-weight='bold'")
              .append(" transform='rotate(").append(angle).append(',').append(x).append(',').append(y).append(")'>")
              .append(code.charAt(i)).append("</text>");
        }
        // 干扰点
        for (int i = 0; i < 30; i++) {
            int cx = RANDOM.nextInt(120), cy = RANDOM.nextInt(46);
            int gray = 100 + RANDOM.nextInt(155);
            sb.append("<circle cx='").append(cx).append("' cy='").append(cy)
              .append("' r='1' fill='rgb(").append(gray).append(',').append(gray).append(',').append(gray).append(")'/>");
        }
        sb.append("</svg>");
        return sb.toString();
    }

    public record CaptchaResult(String code, String base64Image) {
    }
}
