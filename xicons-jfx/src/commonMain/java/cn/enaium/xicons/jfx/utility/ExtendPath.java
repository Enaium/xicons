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

package cn.enaium.xicons.jfx.utility;

import javafx.scene.paint.Color;
import javafx.collections.ObservableList;
import javafx.scene.shape.*;

public class ExtendPath extends Path {
    private boolean fillEnabled = true;

    public ExtendPath() {
        // JavaFX defaults Shape.strokeWidth to 1.0, which would outline every
        // filled shape and render the icon bolder than its SVG. The generator
        // only sets a width on shapes that are actually stroked.
        setStrokeWidth(0);
    }

    public void setFillEnabled(boolean fillEnabled) {
        this.fillEnabled = fillEnabled;
    }

    public boolean isFillEnabled() {
        return fillEnabled;
    }

    private double fillOpacity = 1.0;
    private Color fillColor;
    private Color strokeColor;

    public void setFillOpacity(double fillOpacity) {
        this.fillOpacity = fillOpacity;
    }

    public double getFillOpacity() {
        return fillOpacity;
    }

    /** Explicit fill color from the SVG; null inherits the icon color. */
    public void setFillColor(Color fillColor) {
        this.fillColor = fillColor;
    }

    public Color getFillColor() {
        return fillColor;
    }

    /** Explicit stroke color from the SVG; null inherits the icon color. */
    public void setStrokeColor(Color strokeColor) {
        this.strokeColor = strokeColor;
    }

    public Color getStrokeColor() {
        return strokeColor;
    }

    public void setStrokeLineCap(String cap) {
        switch (cap) {
            case "round":
                super.setStrokeLineCap(StrokeLineCap.ROUND);
                break;
            case "square":
                super.setStrokeLineCap(StrokeLineCap.SQUARE);
                break;
            default:
                super.setStrokeLineCap(StrokeLineCap.BUTT);
        }
    }

    public void setStrokeLineJoin(String join) {
        switch (join) {
            case "round":
                super.setStrokeLineJoin(StrokeLineJoin.ROUND);
                break;
            case "bevel":
                super.setStrokeLineJoin(StrokeLineJoin.BEVEL);
                break;
            default:
                super.setStrokeLineJoin(StrokeLineJoin.MITER);
        }
    }

    public void evenOdd() {
        setFillRule(FillRule.EVEN_ODD);
    }

    public void moveTo(double x, double y) {
        getElements().add(new MoveTo(x, y));
    }

    public void lineTo(double x, double y) {
        getElements().add(new LineTo(x, y));
    }

    public void quadTo(double controlX, double controlY, double x, double y) {
        getElements().add(new QuadCurveTo(controlX, controlY, x, y));
    }

    public void curveTo(double controlX1, double controlY1, double controlX2, double controlY2, double x, double y) {
        getElements().add(new CubicCurveTo(controlX1, controlY1, controlX2, controlY2, x, y));
    }

    public void arcTo(double radiusX, double radiusY, double xAxisRotation, boolean largeArcFlag, boolean sweepFlag, double x, double y) {
        getElements().add(new ArcTo(radiusX, radiusY, xAxisRotation, x, y, largeArcFlag, sweepFlag));
    }

    public void close() {
        getElements().add(new ClosePath());
    }

    public void horizontalLineTo(double x) {
        getElements().add(new LineTo(x, getCurrentY()));
    }

    public void verticalLineTo(double y) {
        getElements().add(new LineTo(getCurrentX(), y));
    }

    public void scale(double x, double y) {
        javafx.scene.transform.Affine affine = new javafx.scene.transform.Affine();
        affine.appendScale(x, y);
        getTransforms().add(affine);
    }

    public void translate(double x, double y) {
        javafx.scene.transform.Affine affine = new javafx.scene.transform.Affine();
        affine.appendTranslation(x, y);
        getTransforms().add(affine);
    }

    private double getCurrentX() {
        ObservableList<PathElement> elements = getElements();
        if (elements.isEmpty()) {
            return 0.0;
        }
        PathElement last = elements.get(elements.size() - 1);
        if (last instanceof MoveTo) {
            return ((MoveTo) last).getX();
        } else if (last instanceof LineTo) {
            return ((LineTo) last).getX();
        } else if (last instanceof QuadCurveTo) {
            return ((QuadCurveTo) last).getX();
        } else if (last instanceof CubicCurveTo) {
            return ((CubicCurveTo) last).getX();
        } else if (last instanceof ArcTo) {
            return ((ArcTo) last).getX();
        }
        return 0.0;
    }

    private double getCurrentY() {
        ObservableList<PathElement> elements = getElements();
        if (elements.isEmpty()) {
            return 0.0;
        }
        PathElement last = elements.get(elements.size() - 1);
        if (last instanceof MoveTo) {
            return ((MoveTo) last).getY();
        } else if (last instanceof LineTo) {
            return ((LineTo) last).getY();
        } else if (last instanceof QuadCurveTo) {
            return ((QuadCurveTo) last).getY();
        } else if (last instanceof CubicCurveTo) {
            return ((CubicCurveTo) last).getY();
        } else if (last instanceof ArcTo) {
            return ((ArcTo) last).getY();
        }
        return 0.0;
    }
}
