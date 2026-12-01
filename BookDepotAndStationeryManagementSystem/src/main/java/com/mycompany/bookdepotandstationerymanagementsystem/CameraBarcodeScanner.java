/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.bookdepotandstationerymanagementsystem;
import com.github.sarxos.webcam.Webcam;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.Result;
import com.google.zxing.ResultPoint;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

public class CameraBarcodeScanner extends JDialog {
    private static final int PREVIEW_WIDTH = 700;
    private static final int PREVIEW_HEIGHT = 460;
    private Webcam webcam;
    private volatile boolean scanning = true;
    private volatile boolean barcodeDetected = false;
    private volatile boolean resultDelivered = false;
    private final Consumer<String> onBarcodeDetected;
    private BarcodePreviewPanel previewPanel;
    private JLabel instructionLabel;
    public CameraBarcodeScanner( Window owner, Consumer<String> onBarcodeDetected) {
        super(owner,"Camera Barcode Scanner",java.awt.Dialog.ModalityType.MODELESS);
        this.onBarcodeDetected = onBarcodeDetected;
        setLayout(new BorderLayout());
        setSize(PREVIEW_WIDTH, PREVIEW_HEIGHT + 80);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        openCamera();
        setLocationRelativeTo(owner);
    }

    private void openCamera() {
        webcam = Webcam.getDefault();
        if (webcam == null) {
            instructionLabel = new JLabel("No camera was found on this laptop.",SwingConstants.CENTER);
            add(instructionLabel, BorderLayout.CENTER);
            return;
        }
        try {
            setBalancedCameraResolution();
            webcam.open();
            instructionLabel = new JLabel( "Keep barcode inside the guide box", SwingConstants.CENTER);
            instructionLabel.setFont(new Font("Segoe UI",Font.BOLD,15));
            instructionLabel.setForeground(new Color(0, 0, 102));
            previewPanel = new BarcodePreviewPanel();
            add(instructionLabel, BorderLayout.NORTH);
            add(previewPanel, BorderLayout.CENTER);
            startBarcodeDetection();
        } catch (Exception e) {
            instructionLabel = new JLabel( "Could not open camera: " + e.getMessage(), SwingConstants.CENTER);
            add(instructionLabel, BorderLayout.CENTER);
        }
    }

    private void setBalancedCameraResolution() {
        Dimension[] sizes = webcam.getViewSizes();
        if (sizes == null || sizes.length == 0) {
            return;
        }
        int targetWidth = 1280;
        int targetHeight = 720;
        Dimension selectedSize = sizes[0];
        long smallestDifference =Math.abs( ((long) selectedSize.width * selectedSize.height) - ((long) targetWidth * targetHeight));
        for (int i = 1; i < sizes.length; i++) {
            long currentDifference = Math.abs( ((long) sizes[i].width * sizes[i].height) - ((long) targetWidth * targetHeight));
            if (currentDifference < smallestDifference) {
                selectedSize = sizes[i];
                smallestDifference = currentDifference;
            }
        }
        webcam.setViewSize(selectedSize);
    }

    private void startBarcodeDetection() {
        Thread scannerThread = new Thread(() -> {
            MultiFormatReader reader = new MultiFormatReader();
            Map<DecodeHintType, Object> hints =new EnumMap<>(DecodeHintType.class);
            hints.put( DecodeHintType.TRY_HARDER, Boolean.TRUE);
            /*
             * CODE_128 handles text barcodes such as:
             * SVR 2 Urdu
             *
             * EAN formats handle numeric shop barcodes.
             */
            hints.put(DecodeHintType.POSSIBLE_FORMATS,EnumSet.of(BarcodeFormat.CODE_128,BarcodeFormat.EAN_13,BarcodeFormat.EAN_8));
            String previousBarcode = "";
            int consecutiveMatches = 0;
            while (scanning) {
                try {
                    BufferedImage image = webcam.getImage();
                    if (image == null) {
                        pauseScanner();
                        continue;
                    }
                    SwingUtilities.invokeLater(() -> {
                        if (previewPanel != null) {
                            previewPanel.setCameraFrame(image);
                        }
                    });
                    BufferedImageLuminanceSource source = new BufferedImageLuminanceSource(image);
                    BinaryBitmap bitmap = new BinaryBitmap(
                            new HybridBinarizer(source));
                    Result result = reader.decode(bitmap, hints);
                    if (result == null
                            || result.getText() == null
                            || result.getText().trim().isEmpty()) {
                        pauseScanner();
                        continue;
                    }
                    String barcode = result.getText().trim();
                    /*
                     * Same barcode must be detected 3 continuous times.
                     * Random or blurry wrong reads are rejected.
                     */
                    if (barcode.equals(previousBarcode)) {
                        consecutiveMatches++;
                    } else {
                        previousBarcode = barcode;
                        consecutiveMatches = 1;
                    }
                    if (consecutiveMatches < 3) {
                        pauseScanner();
                        continue;
                    }
                    ResultPoint[] points =result.getResultPoints();
                    barcodeDetected = true;
                    scanning = false;
                    SwingUtilities.invokeLater(() -> {
                        if (previewPanel != null) {
                            previewPanel.showDetectedBarcode(points,image.getWidth(),image.getHeight());
                        }
                        instructionLabel.setText( "Barcode detected: " + barcode);
                        instructionLabel.setForeground( new Color(0, 130, 0));
                    });
                    Thread.sleep(200);
                    SwingUtilities.invokeLater(() -> {
                        if (!barcodeDetected || resultDelivered) {
                            return;
                        }
                        resultDelivered = true;
                        closeCamera();
                        dispose();
                        onBarcodeDetected.accept(barcode);
                    });
                    return;
                } catch (Exception e) {
                    reader.reset();
                    pauseScanner();
                }
            }
        });
        scannerThread.setDaemon(true);
        scannerThread.start();
    }

    private void pauseScanner() {
        try {
            Thread.sleep(25);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void closeCamera() {
        scanning = false;
        if (webcam != null && webcam.isOpen()) {
            webcam.close();
        }
    }
    @Override
    public void dispose() {
        closeCamera();
        super.dispose();
    }

    private static class BarcodePreviewPanel extends JPanel {
        private BufferedImage cameraFrame;
        private ResultPoint[] detectedPoints;
        private int sourceWidth;
        private int sourceHeight;
        private boolean barcodeFound;
        BarcodePreviewPanel() {
            setBackground(Color.BLACK);
            setPreferredSize(new Dimension(PREVIEW_WIDTH,PREVIEW_HEIGHT));
        }
        void setCameraFrame(BufferedImage image) {
            cameraFrame = image;
            repaint();
        }

        void showDetectedBarcode( ResultPoint[] points, int imageWidth, int imageHeight) {
            detectedPoints = points;
            sourceWidth = imageWidth;
            sourceHeight = imageHeight;
            barcodeFound = true;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (cameraFrame == null) {
                return;
            }
            Graphics2D graphics2D =(Graphics2D) graphics.create();
            graphics2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            graphics2D.drawImage(cameraFrame,0,0,getWidth(),getHeight(),null);
            if (barcodeFound&& detectedPoints != null&& detectedPoints.length > 0&& sourceWidth > 0&& sourceHeight > 0) {
                drawGreenBarcodeBorder(graphics2D);
            } else {
                drawGuideBox(graphics2D);
            }
            graphics2D.dispose();
        }

        private void drawGuideBox(Graphics2D graphics2D) {
            int boxWidth = getWidth() / 2;
            int boxHeight = getHeight() / 4;
            int x = (getWidth() - boxWidth) / 2;
            int y = (getHeight() - boxHeight) / 2;
            graphics2D.setColor(new Color(255, 255, 255, 180));
            graphics2D.setStroke(new BasicStroke(2));
            graphics2D.drawRoundRect(x,y,boxWidth,boxHeight,15,15);
            graphics2D.setFont(new Font("Segoe UI",Font.BOLD,14));
            graphics2D.drawString("Keep barcode inside this area",x + 15,y - 10);
        }
        
        private void drawGreenBarcodeBorder(Graphics2D graphics2D) {
            float minimumX = detectedPoints[0].getX();
            float maximumX = detectedPoints[0].getX();
            float minimumY = detectedPoints[0].getY();
            float maximumY = detectedPoints[0].getY();
            for (int i = 1; i < detectedPoints.length; i++) {
                ResultPoint point = detectedPoints[i];
                minimumX = Math.min(minimumX, point.getX());
                maximumX = Math.max(maximumX, point.getX());
                minimumY = Math.min(minimumY, point.getY());
                maximumY = Math.max(maximumY, point.getY());
            }
            float scaleX =(float) getWidth() / sourceWidth;
            float scaleY =(float) getHeight() / sourceHeight;
            int padding = 18;
            int x = Math.max(0,Math.round(minimumX * scaleX) - padding);
            int y = Math.max(0,Math.round(minimumY * scaleY) - padding);
            int width = Math.min(getWidth() - x,Math.round((maximumX - minimumX) * scaleX)+ (padding * 2));
            int height = Math.min(getHeight() - y,Math.round((maximumY - minimumY) * scaleY)+ (padding * 2));
            graphics2D.setColor(new Color(0, 220, 70));
            graphics2D.setStroke(new BasicStroke(4));
            graphics2D.drawRoundRect(x,y,Math.max(width, 70),Math.max(height, 45),12,12);
            graphics2D.setFont(new Font("Segoe UI",Font.BOLD,15));
            graphics2D.drawString("BARCODE DETECTED",x,Math.max(22, y - 8));
        }
    }
}