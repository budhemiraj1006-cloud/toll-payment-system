package com.example.toll_plaza_system.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.EnumMap;
import java.util.Map;

@Service
public class QRCodeService {

    private static final int QR_CODE_SIZE = 300;
    private static final String IMAGE_FORMAT = "PNG";

    /**
     * Generate QR code as Base64 encoded string
     * @param content The content to encode in QR code
     * @return Base64 encoded QR code image
     * @throws WriterException if QR code generation fails
     * @throws IOException if image processing fails
     */
    public String generateQRCodeAsBase64(String content) throws WriterException, IOException {
        BitMatrix bitMatrix = generateQRCodeBitMatrix(content);
        BufferedImage image = MatrixToImageWriter.toBufferedImage(bitMatrix);
        
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, IMAGE_FORMAT, baos);
        byte[] imageBytes = baos.toByteArray();
        
        return Base64.getEncoder().encodeToString(imageBytes);
    }

    /**
     * Generate QR code as byte array
     * @param content The content to encode in QR code
     * @return QR code image as byte array
     * @throws WriterException if QR code generation fails
     * @throws IOException if image processing fails
     */
    public byte[] generateQRCodeAsBytes(String content) throws WriterException, IOException {
        BitMatrix bitMatrix = generateQRCodeBitMatrix(content);
        BufferedImage image = MatrixToImageWriter.toBufferedImage(bitMatrix);
        
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, IMAGE_FORMAT, baos);
        return baos.toByteArray();
    }

    /**
     * Generate QR code as data URL for direct embedding in HTML
     * @param content The content to encode in QR code
     * @return Data URL string (data:image/png;base64,...)
     * @throws WriterException if QR code generation fails
     * @throws IOException if image processing fails
     */
    public String generateQRCodeAsDataUrl(String content) throws WriterException, IOException {
        String base64Image = generateQRCodeAsBase64(content);
        return "data:image/png;base64," + base64Image;
    }

    /**
     * Generate BitMatrix for QR code
     * @param content The content to encode
     * @return BitMatrix for the QR code
     * @throws WriterException if encoding fails
     */
    private BitMatrix generateQRCodeBitMatrix(String content) throws WriterException {
        QRCodeWriter qrCodeWriter = new QRCodeWriter();
        
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.MARGIN, 1);
        
        return qrCodeWriter.encode(content, BarcodeFormat.QR_CODE, QR_CODE_SIZE, QR_CODE_SIZE, hints);
    }

    /**
     * Generate payment QR code with payment URL
     * @param paymentUrl The Stripe payment URL
     * @param amount Payment amount for display
     * @param description Payment description
     * @return QR code as data URL
     * @throws WriterException if QR code generation fails
     * @throws IOException if image processing fails
     */
    public String generatePaymentQRCode(String paymentUrl, String amount, String description) 
            throws WriterException, IOException {
        
        // For payment QR codes, we'll just encode the payment URL
        // In a more advanced implementation, you could create a JSON with metadata
        return generateQRCodeAsDataUrl(paymentUrl);
    }
}
