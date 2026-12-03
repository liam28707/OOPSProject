package com.campus.hub.gui;

import com.campus.hub.model.BookingStatus;
import com.campus.hub.model.Room;
import com.campus.hub.model.TimeSlot;
import com.campus.hub.storage.DataStore;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.JPanel;

/** Java2D bar chart: share of the 30 weekly slots each room is used (classes + approved bookings). */
public final class UtilizationChartPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private transient Map<Room, Double> usage = new LinkedHashMap<>();

    public UtilizationChartPanel() {
        setBackground(Color.WHITE);
    }

    public void reload() {
        DataStore s = DataStore.getInstance();
        Map<Room, Double> u = new LinkedHashMap<>();
        int slots = TimeSlot.DAYS * TimeSlot.PERIODS;
        for (Room r : s.rooms().findAll()) {
            long used = s.getTimetable().findByRoom(r).size()
                    + s.bookings().findAll().stream()
                    .filter(b -> b.getRoom().equals(r) && b.getStatus() == BookingStatus.APPROVED).count();
            u.put(r, used * 100.0 / slots);
        }
        usage = u;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        int left = 70;
        int right = 30;
        int top = 60;
        int bottom = 70;
        int chartH = h - top - bottom;
        int chartW = w - left - right;

        g2.setColor(Color.DARK_GRAY);
        g2.setFont(getFont().deriveFont(Font.BOLD, 16f));
        g2.drawString("Room utilization (% of 30 weekly slots)", left, 32);

        // horizontal grid lines and y-axis labels every 25%
        g2.setFont(getFont().deriveFont(12f));
        for (int pct = 0; pct <= 100; pct += 25) {
            int y = top + chartH - chartH * pct / 100;
            g2.setColor(new Color(0xE0E0E0));
            g2.drawLine(left, y, left + chartW, y);
            g2.setColor(Color.GRAY);
            g2.drawString(pct + "%", left - 40, y + 4);
        }
        g2.setColor(Color.DARK_GRAY);
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawLine(left, top, left, top + chartH);
        g2.drawLine(left, top + chartH, left + chartW, top + chartH);

        if (usage.isEmpty()) {
            g2.drawString("No rooms yet.", left + 20, top + 30);
            g2.dispose();
            return;
        }
        int n = usage.size();
        int slot = chartW / n;
        int barW = Math.max(12, slot * 3 / 5);
        int i = 0;
        FontMetrics fm = g2.getFontMetrics();
        for (Map.Entry<Room, Double> e : usage.entrySet()) {
            int x = left + i * slot + (slot - barW) / 2;
            int barH = (int) Math.round(chartH * Math.min(100, e.getValue()) / 100.0);
            int y = top + chartH - barH;
            g2.setColor(Color.getHSBColor(0.58f - 0.07f * (i % 4), 0.55f, 0.85f));
            g2.fillRect(x, y, barW, barH);
            g2.setColor(Color.DARK_GRAY);
            String pct = String.format("%.0f%%", e.getValue());
            g2.drawString(pct, x + (barW - fm.stringWidth(pct)) / 2, y - 6);
            String name = e.getKey().getName();
            g2.drawString(name, x + (barW - fm.stringWidth(name)) / 2, top + chartH + 18);
            String type = e.getKey().getType() + " / " + e.getKey().getCapacity();
            g2.setColor(Color.GRAY);
            g2.drawString(type, x + (barW - fm.stringWidth(type)) / 2, top + chartH + 34);
            i++;
        }
        g2.dispose();
    }
}
