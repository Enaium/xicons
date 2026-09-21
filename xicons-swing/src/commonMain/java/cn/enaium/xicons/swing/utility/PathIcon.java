/*
 * Copyright (c) 2025 Enaium
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package cn.enaium.xicons.swing.utility;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * @author Enaium
 */
public abstract class PathIcon implements Icon {

    private int width = 24;
    private int height = 24;
    private Color color = Color.BLACK;

    public void setWidth(int width) {
        this.width = width;
    }

    public void setHeight(int height) {
        this.height = height;
    }

    public void setColor(Color color) {
        this.color = color;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2d.scale(width / 24.0, height / 24.0);
        for (ExtendPath path : paths()) {
            if (path.isFillEnabled()) {
                // Explicit SVG colors win; otherwise the icon color is used.
                g2d.setColor(path.getFillColor() != null ? path.getFillColor() : color);
                if (path.getFillOpacity() < 1.0) {
                    // Translucent layers (e.g. twotone backgrounds).
                    Graphics2D tg = (Graphics2D) g2d.create();
                    tg.setComposite(AlphaComposite.SrcOver.derive((float) path.getFillOpacity()));
                    tg.setColor(g2d.getColor());
                    tg.fill(path);
                    tg.dispose();
                } else {
                    g2d.fill(path);
                }
            }
            if (path.getStrokeWidth() > 0) {
                g2d.setColor(path.getStrokeColor() != null ? path.getStrokeColor() : color);
                g2d.setStroke(new BasicStroke((float) path.getStrokeWidth(), path.getStrokeCap(), path.getStrokeJoin()));
                g2d.draw(path);
            }
        }
    }

    public abstract List<ExtendPath> paths();

    public ExtendPath path() {
        return paths().get(0);
    }

    @Override
    public int getIconWidth() {
        return width;
    }

    @Override
    public int getIconHeight() {
        return height;
    }
}
