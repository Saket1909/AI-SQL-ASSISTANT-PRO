package com.aisqlassistant.gui.components;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;

/**
 * Small animated "thinking" spinner shown next to buttons while a Gemini
 * request is in flight. Purely decorative but gives clear feedback that the
 * app is working instead of appearing frozen.
 */
public class LoadingSpinner extends JComponent {

    private final Timer timer;
    private int angle = 0;
    private boolean spinning = false;

    public LoadingSpinner() {
        setPreferredSize(new Dimension(24, 24));
        timer = new Timer(80, e -> {
            angle = (angle + 30) % 360;
            repaint();
        });
        setVisible(false);
    }

    public void start() {
        spinning = true;
        setVisible(true);
        timer.start();
    }

    public void stop() {
        spinning = false;
        timer.stop();
        setVisible(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (!spinning) return;
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int size = Math.min(getWidth(), getHeight());
        int dotCount = 8;
        int radius = size / 2 - 4;
        int cx = getWidth() / 2;
        int cy = getHeight() / 2;

        for (int i = 0; i < dotCount; i++) {
            double theta = Math.toRadians(angle + (360.0 / dotCount) * i);
            int dotX = (int) (cx + radius * Math.cos(theta));
            int dotY = (int) (cy + radius * Math.sin(theta));
            float alpha = (float) (i + 1) / dotCount;
            g2.setColor(new Color(0.30f, 0.55f, 0.95f, alpha));
            int dotSize = 4;
            g2.fill(new Ellipse2D.Double(dotX - dotSize / 2.0, dotY - dotSize / 2.0, dotSize, dotSize));
        }
        g2.dispose();
    }
}
