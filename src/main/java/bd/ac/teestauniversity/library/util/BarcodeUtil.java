package bd.ac.teestauniversity.library.util;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.oned.Code128Writer;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.client.j2se.MatrixToImageWriter;

import java.awt.image.BufferedImage;

public class BarcodeUtil {

    /** Generate Code128 barcode image for given text. */
    public static BufferedImage generateCode128(String text, int width, int height) {
        Code128Writer writer = new Code128Writer();

        // ZXing 3.5.x does NOT throw WriterException for Code128
        BitMatrix bm = writer.encode(text, BarcodeFormat.CODE_128, width, height);

        return MatrixToImageWriter.toBufferedImage(bm);
    }
}
