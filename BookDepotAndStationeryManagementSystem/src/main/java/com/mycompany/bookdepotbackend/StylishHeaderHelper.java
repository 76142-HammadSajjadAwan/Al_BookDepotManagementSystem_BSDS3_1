package com.mycompany.bookdepotbackend;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Frame;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.HierarchyEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.util.IdentityHashMap;
import java.util.Map;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JViewport;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.plaf.basic.BasicLabelUI;
import javax.swing.plaf.basic.BasicPanelUI;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;

public class StylishHeaderHelper {

    public static final int HEADER_HEIGHT = 84;

    private static final String URDU_TITLE = "البدر بُک ڈپو";
    private static final String URDU_SUBTITLE = "کتب و اسٹیشنری • چناری";

    private static final Font TITLE_FONT = new Font("Segoe UI", Font.BOLD, 26);
    private static final Font SUB_FONT = new Font("Segoe UI", Font.BOLD, 12);
    private static final Font TAG_GOLD_FONT = new Font("Segoe UI", Font.BOLD, 12);
    private static final Font TAG_MAIN_FONT = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font TAG_SUB_FONT = new Font("Segoe UI", Font.PLAIN, 11);

    private static volatile BufferedImage cachedUrduBlock = null;
    private static volatile boolean urduScheduled = false;

    public static void applyToPanel(JPanel headerPanel) {
        if (headerPanel == null) {
            return;
        }

        applyWindowIcon(headerPanel);

        if (!urduScheduled && cachedUrduBlock == null) {
            urduScheduled = true;
            Timer delayTimer = new Timer(400, e -> startUrduBackgroundRender());
            delayTimer.setRepeats(false);
            delayTimer.start();
        }

        String foundTitle = "AL-BADR BOOK DEPOT";
        String foundSubtitle = "BOOK & STATIONERY MANAGEMENT SYSTEM";
        int largestFontSize = 0;

        Component[] children = headerPanel.getComponents();
        for (int i = 0; i < children.length; i++) {
            Component comp = children[i];
            if (comp instanceof JLabel) {
                JLabel lbl = (JLabel) comp;
                String txt = lbl.getText() == null ? "" : lbl.getText().trim();
                if (!txt.isEmpty()) {
                    int size = lbl.getFont() != null ? lbl.getFont().getSize() : 12;
                    if (txt.toUpperCase().contains("AL-BADR") || size > largestFontSize) {
                        if (largestFontSize > 0 && !foundTitle.toUpperCase().contains("AL-BADR")) {
                            foundSubtitle = foundTitle;
                        }
                        foundTitle = txt;
                        largestFontSize = size;
                    } else {
                        foundSubtitle = txt;
                    }
                }
                lbl.setUI(new BasicLabelUI() {
                    @Override
                    public void paint(Graphics g, JComponent c) {
                    }
                });
            }
        }

        Dimension pref = headerPanel.getPreferredSize();
        int targetW = (pref != null && pref.width > 0) ? pref.width : 1200;
        headerPanel.setPreferredSize(new Dimension(targetW, HEADER_HEIGHT));
        headerPanel.setMinimumSize(new Dimension(100, HEADER_HEIGHT));
        headerPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, HEADER_HEIGHT));

        final String mainTitle = foundTitle;
        final String subTitle = foundSubtitle.toUpperCase();

        final int screenW = Math.max(Toolkit.getDefaultToolkit().getScreenSize().width, targetW);
        final int initialLeft = computeLeftStart(headerPanel, screenW);
        final BufferedImage preBuiltBanner = new BufferedImage(screenW, HEADER_HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D preG = preBuiltBanner.createGraphics();
        paintStylishHeader(preG, screenW, HEADER_HEIGHT, initialLeft, mainTitle, subTitle, cachedUrduBlock);
        preG.dispose();

        headerPanel.setUI(new BasicPanelUI() {
            private BufferedImage bannerCache = preBuiltBanner;
            private int lastW = screenW;
            private int lastH = HEADER_HEIGHT;
            private int lastLeft = initialLeft;
            private boolean hadUrdu = (cachedUrduBlock != null);

            @Override
            public Dimension getPreferredSize(JComponent c) {
                return new Dimension(targetW, HEADER_HEIGHT);
            }

            @Override
            public Dimension getMinimumSize(JComponent c) {
                return new Dimension(100, HEADER_HEIGHT);
            }

            @Override
            public Dimension getMaximumSize(JComponent c) {
                return new Dimension(Integer.MAX_VALUE, HEADER_HEIGHT);
            }

            @Override
            public void paint(Graphics g, JComponent c) {
                int w = c.getWidth();
                int h = c.getHeight();
                if (w <= 0 || h <= 0) {
                    return;
                }
                int currentLeft = computeLeftStart(c, w);
                BufferedImage urduImg = cachedUrduBlock;
                boolean hasUrduNow = (urduImg != null);

                if (bannerCache == null || lastW != w || lastH != h || lastLeft != currentLeft || hadUrdu != hasUrduNow) {
                    bannerCache = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
                    Graphics2D bg = bannerCache.createGraphics();
                    paintStylishHeader(bg, w, h, currentLeft, mainTitle, subTitle, urduImg);
                    bg.dispose();
                    lastW = w;
                    lastH = h;
                    lastLeft = currentLeft;
                    hadUrdu = hasUrduNow;
                }
                g.drawImage(bannerCache, 0, 0, null);
            }
        });

        headerPanel.revalidate();

        headerPanel.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && headerPanel.isShowing()) {
                applyWindowIcon(headerPanel);
                scheduleViewportFit(headerPanel);
            }
        });

        if (headerPanel.isShowing()) {
            scheduleViewportFit(headerPanel);
        }
    }

    private static void applyWindowIcon(JPanel headerPanel) {
        Window win = SwingUtilities.getWindowAncestor(headerPanel);
        if (win instanceof Frame) {
            Frame frame = (Frame) win;
            if (frame.getIconImage() == null) {
                URL iconUrl = StylishHeaderHelper.class.getResource("/window_icon_book_32.png");
                if (iconUrl != null) {
                    frame.setIconImage(new ImageIcon(iconUrl).getImage());
                }
            }
        }
    }

    private static void scheduleViewportFit(JPanel headerPanel) {
        Timer t = new Timer(60, evt -> fitWindowContentIfOverflowing(headerPanel));
        t.setRepeats(false);
        t.start();
    }

    @SuppressWarnings("unchecked")
    private static void fitWindowContentIfOverflowing(JPanel headerPanel) {
        applyWindowIcon(headerPanel);
        Window win = SwingUtilities.getWindowAncestor(headerPanel);
        if (!(win instanceof JFrame)) {
            return;
        }
        JFrame frame = (JFrame) win;
        Container content = frame.getContentPane();
        tuneScrollables(content);

        JScrollPane outerScroll = null;
        JPanel mainPanel = null;

        if (content.getComponentCount() == 1 && content.getComponent(0) instanceof JScrollPane) {
            outerScroll = (JScrollPane) content.getComponent(0);
            Component view = outerScroll.getViewport().getView();
            if (view instanceof JPanel) {
                mainPanel = (JPanel) view;
            }
        } else if (content.getComponentCount() == 1 && content.getComponent(0) instanceof JPanel) {
            mainPanel = (JPanel) content.getComponent(0);
        } else if (content instanceof JPanel && content.getComponentCount() > 1) {
            mainPanel = (JPanel) content;
        }

        if (mainPanel == null) {
            return;
        }

        final JPanel targetMain = mainPanel;
        final JScrollPane targetScroll = outerScroll;

        if (!Boolean.TRUE.equals(frame.getRootPane().getClientProperty("viewportFitListenerAdded"))) {
            frame.getRootPane().putClientProperty("viewportFitListenerAdded", Boolean.TRUE);
            frame.addComponentListener(new ComponentAdapter() {
                @Override
                public void componentResized(ComponentEvent e) {
                    SwingUtilities.invokeLater(() -> fitWindowContentIfOverflowing(headerPanel));
                }
            });
        }

        Map<Component, Rectangle> origMap =
                (Map<Component, Rectangle>) targetMain.getClientProperty("origBoundsMap");
        Dimension origPref = (Dimension) targetMain.getClientProperty("origPrefSize");

        if (origMap == null) {
            targetMain.doLayout();
            origMap = new IdentityHashMap<>();
            recordBoundsRecursively(targetMain, headerPanel, origMap);
            Dimension p = targetMain.getPreferredSize();
            int w = (p != null && p.width > 0) ? p.width : targetMain.getWidth();
            int h = (p != null && p.height > 0) ? p.height : targetMain.getHeight();
            origPref = new Dimension(w, h);
            targetMain.putClientProperty("origBoundsMap", origMap);
            targetMain.putClientProperty("origPrefSize", origPref);
        }

        Rectangle usableScreen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int viewportH = (targetScroll != null && targetScroll.getViewport().getHeight() > 200)
                ? targetScroll.getViewport().getHeight()
                : (content.getHeight() > 200 ? content.getHeight() : usableScreen.height - 32);

        int headerBottom = HEADER_HEIGHT;
        int origMaxBottom = origPref.height;

        for (Component c : targetMain.getComponents()) {
            Rectangle b = origMap.get(c);
            if (b == null) {
                continue;
            }
            if (c == headerPanel || SwingUtilities.isDescendingFrom(headerPanel, c)) {
                headerBottom = Math.max(headerBottom, b.y + b.height);
            }
            if (b.y + b.height > origMaxBottom) {
                origMaxBottom = b.y + b.height;
            }
        }

        if (origMaxBottom <= viewportH || viewportH <= headerBottom + 120) {
            return;
        }

        double scaleY = (double) (viewportH - headerBottom - 6) / (double) (origMaxBottom - headerBottom);
        if (scaleY >= 0.995) {
            return;
        }
        if (scaleY < 0.72) {
            scaleY = 0.72;
        }

        applyVerticalFit(targetMain, headerPanel, origMap, headerBottom, scaleY, true);

        int fittedH = headerBottom + (int) Math.round((origMaxBottom - headerBottom) * scaleY) + 4;
        targetMain.setPreferredSize(new Dimension(origPref.width, fittedH));
        targetMain.setSize(new Dimension(Math.max(targetMain.getWidth(), origPref.width), fittedH));
        targetMain.revalidate();
        if (targetScroll != null) {
            targetScroll.revalidate();
        }
        frame.repaint();
    }

    private static void recordBoundsRecursively(
            Container container, JPanel headerPanel, Map<Component, Rectangle> map) {
        container.doLayout();
        for (Component c : container.getComponents()) {
            map.put(c, new Rectangle(c.getBounds()));
            if (c instanceof JPanel && c != headerPanel && !SwingUtilities.isDescendingFrom(headerPanel, c)) {
                recordBoundsRecursively((Container) c, headerPanel, map);
            }
        }
    }

    private static void applyVerticalFit(
            Container container, JPanel headerPanel, Map<Component, Rectangle> origMap,
            int headerBottom, double scaleY, boolean isRootMain) {

        container.setLayout(null);
        for (Component c : container.getComponents()) {
            Rectangle b = origMap.get(c);
            if (b == null) {
                continue;
            }
            if (isRootMain && (c == headerPanel || SwingUtilities.isDescendingFrom(headerPanel, c))) {
                c.setBounds(b);
                continue;
            }
            int newY;
            if (isRootMain) {
                int relY = Math.max(0, b.y - headerBottom);
                newY = headerBottom + (int) Math.round(relY * scaleY);
            } else {
                newY = (int) Math.round(b.y * scaleY);
            }
            int newH = Math.max(18, (int) Math.round(b.height * scaleY));

            if (c instanceof JLabel) {
                JLabel lbl = (JLabel) c;
                Icon icon = lbl.getIcon();
                if (icon instanceof ImageIcon) {
                    ImageIcon origIcon = (ImageIcon) lbl.getClientProperty("origIcon");
                    if (origIcon == null) {
                        origIcon = (ImageIcon) icon;
                        lbl.putClientProperty("origIcon", origIcon);
                    }
                    int origW = origIcon.getIconWidth();
                    int origH = origIcon.getIconHeight();
                    if (origW > 0 && origH > 0) {
                        int scaledW = Math.max(12, (int) Math.round(origW * scaleY));
                        int scaledH = Math.max(12, (int) Math.round(origH * scaleY));
                        BufferedImage scaledImg = new BufferedImage(scaledW, scaledH, BufferedImage.TYPE_INT_ARGB);
                        Graphics2D g2 = scaledImg.createGraphics();
                        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                        g2.drawImage(origIcon.getImage(), 0, 0, scaledW, scaledH, null);
                        g2.dispose();
                        lbl.setIcon(new ImageIcon(scaledImg));
                    }
                }
            }

            c.setBounds(b.x, newY, b.width, newH);

            if (c instanceof JPanel && c != headerPanel && !SwingUtilities.isDescendingFrom(headerPanel, c)) {
                applyVerticalFit((Container) c, headerPanel, origMap, headerBottom, scaleY, false);
            }
        }
    }

    private static void tuneScrollables(Container container) {
        for (Component comp : container.getComponents()) {
            if (comp instanceof JScrollPane) {
                JScrollPane sp = (JScrollPane) comp;
                sp.getVerticalScrollBar().setUnitIncrement(24);
                sp.getHorizontalScrollBar().setUnitIncrement(24);
            } else if (comp instanceof JTable) {
                JTable table = (JTable) comp;
                table.setFillsViewportHeight(true);
                if (table.getRowHeight() < 26) {
                    table.setRowHeight(28);
                }
                setupSmartTableColumns(table);
            } else if (comp instanceof JComboBox) {
                styleComboBox((JComboBox<?>) comp);
            }
            if (comp instanceof Container && !(comp instanceof JComboBox) && !(comp instanceof JScrollPane)) {
                tuneScrollables((Container) comp);
            } else if (comp instanceof JScrollPane) {
                Component view = ((JScrollPane) comp).getViewport().getView();
                if (view instanceof Container) {
                    tuneScrollables((Container) view);
                }
            }
        }
    }

    private static void setupSmartTableColumns(JTable table) {
        autoFitTableColumns(table);
        if (Boolean.TRUE.equals(table.getClientProperty("smartColsAttached"))) {
            return;
        }
        table.putClientProperty("smartColsAttached", Boolean.TRUE);

        table.addPropertyChangeListener("model", evt -> {
            if (table.getModel() != null) {
                table.getModel().addTableModelListener(e -> SwingUtilities.invokeLater(() -> autoFitTableColumns(table)));
            }
            SwingUtilities.invokeLater(() -> autoFitTableColumns(table));
        });

        if (table.getModel() != null) {
            table.getModel().addTableModelListener(e -> SwingUtilities.invokeLater(() -> autoFitTableColumns(table)));
        }
    }

    private static void autoFitTableColumns(JTable table) {
        if (table == null) {
            return;
        }

        JTableHeader header = table.getTableHeader();
        if (header != null) {
            header.setResizingAllowed(true);
            header.setReorderingAllowed(true);
            if (header.getResizingColumn() != null) {
                return;
            }
        }

        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        Container parent = table.getParent();
        if (parent instanceof JViewport && parent.getParent() instanceof JScrollPane) {
            JScrollPane sp = (JScrollPane) parent.getParent();
            sp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        }

        TableColumnModel colModel = table.getColumnModel();
        if (colModel == null || colModel.getColumnCount() == 0) {
            return;
        }

        FontMetrics headerFm = (header != null && header.getFont() != null)
                ? header.getFontMetrics(header.getFont())
                : table.getFontMetrics(table.getFont());

        int totalCalculatedWidth = 0;

        for (int col = 0; col < colModel.getColumnCount(); col++) {
            TableColumn column = colModel.getColumn(col);

            column.setResizable(true);
            column.setMinWidth(50);
            column.setMaxWidth(Integer.MAX_VALUE);

            String headerText = String.valueOf(column.getHeaderValue());
            int bestWidth = headerFm.stringWidth(headerText) + 32;

            int rowsToScan = Math.min(table.getRowCount(), 50);
            for (int row = 0; row < rowsToScan; row++) {
                TableCellRenderer renderer = table.getCellRenderer(row, col);
                Component comp = table.prepareRenderer(renderer, row, col);
                bestWidth = Math.max(bestWidth, comp.getPreferredSize().width + 24);
            }

            String lowerHeader = headerText.toLowerCase();
            if (lowerHeader.contains("date") || lowerHeader.contains("time")) {
                bestWidth = Math.max(bestWidth, 175);
            }

            column.setPreferredWidth(bestWidth);
            totalCalculatedWidth += bestWidth;
        }

        int viewportWidth = (parent instanceof JViewport) ? parent.getWidth() : 0;
        if (viewportWidth > 0 && totalCalculatedWidth < viewportWidth) {
            int extraPerCol = (viewportWidth - totalCalculatedWidth) / colModel.getColumnCount();
            for (int col = 0; col < colModel.getColumnCount(); col++) {
                TableColumn column = colModel.getColumn(col);
                column.setPreferredWidth(column.getPreferredWidth() + extraPerCol);
            }
        }
    }

    private static void styleComboBox(JComboBox<?> combo) {
        combo.setOpaque(false);
        combo.setBackground(Color.WHITE);

        javax.swing.border.Border roundedBorder = new javax.swing.border.AbstractBorder() {
            @Override
            public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(204, 204, 208));
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(new java.awt.geom.RoundRectangle2D.Double(
                        x + 0.6, y + 0.6, width - 1.2, height - 1.2, 18, 18));
                g2.dispose();
            }

            @Override
            public java.awt.Insets getBorderInsets(Component c) {
                return new java.awt.Insets(2, 10, 2, 6);
            }
        };

        combo.setBorder(roundedBorder);
        combo.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
            @Override
            protected void installDefaults() {
                super.installDefaults();
                comboBox.setOpaque(false);
                comboBox.setBackground(Color.WHITE);
                comboBox.setBorder(roundedBorder);
            }

            @Override
            public void paint(Graphics g, JComponent c) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fill(new java.awt.geom.RoundRectangle2D.Double(
                        1, 1, c.getWidth() - 2, c.getHeight() - 2, 18, 18));
                g2.dispose();
                super.paint(g, c);
            }

            @Override
            protected JButton createArrowButton() {
                JButton arrowBtn = new JButton() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        int cx = getWidth() / 2;
                        int cy = getHeight() / 2;
                        Path2D arrow = new Path2D.Double();
                        arrow.moveTo(cx - 5, cy - 2);
                        arrow.lineTo(cx, cy + 4);
                        arrow.lineTo(cx + 5, cy - 2);
                        g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        g2.setColor(new Color(0, 0, 102));
                        g2.draw(arrow);
                        g2.dispose();
                    }
                };
                arrowBtn.setOpaque(false);
                arrowBtn.setBorder(javax.swing.BorderFactory.createEmptyBorder());
                arrowBtn.setContentAreaFilled(false);
                arrowBtn.setFocusPainted(false);
                arrowBtn.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
                arrowBtn.setPreferredSize(new Dimension(28, 24));
                return arrowBtn;
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
            }
        });
    }

    private static int computeLeftStart(JComponent c, int w) {
        int leftStart = 28;
        Component[] children = c.getComponents();
        for (int i = 0; i < children.length; i++) {
            if (children[i] instanceof JButton && children[i].isVisible()) {
                int btnRight = children[i].getX() + children[i].getWidth() + 12;
                if (btnRight > leftStart && btnRight < w / 3) {
                    leftStart = btnRight;
                }
            }
        }
        return leftStart;
    }

    private static void startUrduBackgroundRender() {
        Thread t = new Thread(() -> {
            try {
                Font urduMain = new Font("Tahoma", Font.BOLD, 23);
                Font urduSub = new Font("Tahoma", Font.PLAIN, 12);

                BufferedImage temp = new BufferedImage(10, 10, BufferedImage.TYPE_INT_ARGB);
                Graphics2D tg = temp.createGraphics();
                tg.setFont(urduMain);
                int wMain = tg.getFontMetrics().stringWidth(URDU_TITLE);
                tg.setFont(urduSub);
                int wSub = tg.getFontMetrics().stringWidth(URDU_SUBTITLE);
                tg.dispose();

                int blockW = Math.max(wMain, wSub) + 22;
                int blockH = 58;

                BufferedImage urduImg = new BufferedImage(blockW, blockH, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g2 = urduImg.createGraphics();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                g2.setColor(new Color(255, 215, 90, 145));
                g2.fillRect(0, 4, 2, blockH - 8);

                g2.setFont(urduMain);
                int mainX = blockW - wMain;
                int mainY = 26;
                g2.setColor(new Color(0, 0, 25, 170));
                g2.drawString(URDU_TITLE, mainX + 1, mainY + 1);
                g2.setColor(new Color(255, 216, 89));
                g2.drawString(URDU_TITLE, mainX, mainY);

                g2.setFont(urduSub);
                int subX = blockW - wSub;
                int subY = 46;
                g2.setColor(new Color(235, 242, 255));
                g2.drawString(URDU_SUBTITLE, subX, subY);

                g2.dispose();
                cachedUrduBlock = urduImg;

                SwingUtilities.invokeLater(() -> {
                    Window[] windows = Window.getWindows();
                    for (int i = 0; i < windows.length; i++) {
                        if (windows[i].isShowing()) {
                            windows[i].repaint();
                        }
                    }
                });
            } catch (Exception ignored) {
            }
        });
        t.setPriority(Thread.MIN_PRIORITY);
        t.setDaemon(true);
        t.start();
    }

    private static void paintStylishHeader(
            Graphics2D g2, int w, int h, int leftStart,
            String mainTitle, String subTitle, BufferedImage urduImg) {

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        GradientPaint bgGrad = new GradientPaint(
                0, 0, new Color(6, 20, 70),
                w, h, new Color(18, 50, 140));
        g2.setPaint(bgGrad);
        g2.fillRect(0, 0, w, h);

        GradientPaint centerGlow = new GradientPaint(
                w * 0.25f, 0, new Color(255, 255, 255, 0),
                w * 0.5f, h * 0.5f, new Color(70, 125, 240, 36),
                true);
        g2.setPaint(centerGlow);
        g2.fillRect(0, 0, w, h);

        g2.setColor(new Color(212, 175, 55, 130));
        g2.fillRect(0, 0, w, 2);

        GradientPaint goldBar = new GradientPaint(
                0, 0, new Color(184, 134, 11),
                w / 2f, 0, new Color(255, 223, 95),
                true);
        g2.setPaint(goldBar);
        g2.fillRect(0, h - 5, w, 5);
        g2.setColor(new Color(255, 225, 115, 180));
        g2.fillRect(0, h - 9, w, 2);

        g2.setFont(TITLE_FONT);
        FontMetrics fmTitle = g2.getFontMetrics();
        int titleW = fmTitle.stringWidth(mainTitle);
        int titleX = (w - titleW) / 2;

        int badgeSize = 48;
        int leftBlockEnd = leftStart + badgeSize + 150;
        if (w >= 860 && leftBlockEnd < titleX - 16) {
            int badgeY = (h - badgeSize) / 2 - 2;
            drawBookEmblem(g2, leftStart, badgeY, badgeSize);

            g2.setColor(new Color(255, 215, 100, 34));
            g2.setStroke(new BasicStroke(2.0f));
            g2.drawOval(leftStart - 151, (h / 2) - 108, 212, 212);

            int textX = leftStart + badgeSize + 14;
            int midY = (h / 2) - 2;

            g2.setFont(TAG_GOLD_FONT);
            g2.setColor(new Color(255, 212, 82));
            g2.drawString("CHINARI • AJK", textX, midY - 10);

            g2.setFont(TAG_MAIN_FONT);
            g2.setColor(new Color(240, 245, 255));
            g2.drawString("Books & Stationery", textX, midY + 5);

            g2.setFont(TAG_SUB_FONT);
            g2.setColor(new Color(145, 195, 255));
            g2.drawString("Wholesale & Retail Hub", textX, midY + 19);
        }

        if (urduImg != null && w >= 800) {
            int urduX = w - 28 - urduImg.getWidth();
            if (urduX > titleX + titleW + 16) {
                g2.setColor(new Color(255, 215, 100, 30));
                g2.setStroke(new BasicStroke(2.0f));
                g2.drawOval(w - 58, (h / 2) - 108, 212, 212);

                int urduY = (h - urduImg.getHeight()) / 2 - 2;
                g2.drawImage(urduImg, urduX, urduY, null);
            }
        }

        int titleY = (h / 2) - 7;
        g2.setFont(TITLE_FONT);
        g2.setColor(new Color(2, 8, 32, 190));
        g2.drawString(mainTitle, titleX + 2, titleY + 2);
        g2.setColor(Color.WHITE);
        g2.drawString(mainTitle, titleX, titleY);

        g2.setFont(SUB_FONT);
        FontMetrics fmSub = g2.getFontMetrics();
        int subW = fmSub.stringWidth(subTitle);
        int subX = (w - subW) / 2;
        int subY = titleY + 20;

        int lineHalfSpan = Math.max(subW / 2, 110);
        drawTripleDiamondDivider(g2, w / 2, titleY + 6, lineHalfSpan);

        g2.setColor(new Color(255, 202, 72));
        g2.drawString(subTitle, subX, subY);

        drawTripleDiamondDivider(g2, w / 2, subY + 6, lineHalfSpan);
    }

    private static void drawTripleDiamondDivider(Graphics2D g2, int cx, int y, int halfSpan) {
        g2.setStroke(new BasicStroke(1.3f));
        g2.setColor(new Color(255, 208, 82, 185));
        g2.drawLine(cx - halfSpan, y, cx - 22, y);
        g2.drawLine(cx + 22, y, cx + halfSpan, y);

        g2.setColor(new Color(255, 218, 95));
        drawDiamond(g2, cx - 11, y, 3);
        drawDiamond(g2, cx, y, 4);
        drawDiamond(g2, cx + 11, y, 3);
    }

    private static void drawBookEmblem(Graphics2D g2, int x, int y, int size) {
        g2.setColor(new Color(10, 26, 80));
        g2.fillOval(x, y, size, size);

        g2.setStroke(new BasicStroke(2.0f));
        g2.setColor(new Color(255, 212, 78));
        g2.drawOval(x, y, size, size);

        int moonSize = (int) (size * 0.36);
        int moonX = x + (int) (size * 0.38);
        int moonY = y + (int) (size * 0.14);
        g2.setColor(new Color(255, 218, 95));
        g2.fill(new Arc2D.Double(moonX, moonY, moonSize, moonSize, 45, 245, Arc2D.PIE));

        int cx = x + size / 2;
        int bookTop = y + (int) (size * 0.48);
        int bookBottom = y + (int) (size * 0.77);
        int halfW = (int) (size * 0.31);

        Path2D leftPage = new Path2D.Double();
        leftPage.moveTo(cx, bookTop + 3);
        leftPage.quadTo(cx - halfW * 0.5, bookTop - 2, cx - halfW, bookTop + 2);
        leftPage.lineTo(cx - halfW, bookBottom);
        leftPage.quadTo(cx - halfW * 0.5, bookBottom - 3, cx, bookBottom + 2);
        leftPage.closePath();

        Path2D rightPage = new Path2D.Double();
        rightPage.moveTo(cx, bookTop + 3);
        rightPage.quadTo(cx + halfW * 0.5, bookTop - 2, cx + halfW, bookTop + 2);
        rightPage.lineTo(cx + halfW, bookBottom);
        rightPage.quadTo(cx + halfW * 0.5, bookBottom - 3, cx, bookBottom + 2);
        rightPage.closePath();

        g2.setColor(Color.WHITE);
        g2.fill(leftPage);
        g2.fill(rightPage);

        g2.setStroke(new BasicStroke(1.2f));
        g2.setColor(new Color(255, 195, 55));
        g2.draw(leftPage);
        g2.draw(rightPage);
    }

    private static void drawDiamond(Graphics2D g2, int cx, int cy, int r) {
        Path2D diamond = new Path2D.Double();
        diamond.moveTo(cx, cy - r);
        diamond.lineTo(cx + r, cy);
        diamond.lineTo(cx, cy + r);
        diamond.lineTo(cx - r, cy);
        diamond.closePath();
        g2.fill(diamond);
    }
}