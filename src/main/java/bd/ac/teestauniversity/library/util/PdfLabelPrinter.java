package bd.ac.teestauniversity.library.util;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

public class PdfLabelPrinter {

    /**
     * Create a simple PDF containing barcode images (one per page or arranged).
     * pdfPath: output file path.
     * images: BufferedImage array to place.
     */
    public static void printLabels(String pdfPath, BufferedImage[] images) {
        try (PDDocument doc = new PDDocument()) {
            for (BufferedImage img : images) {
                PDPage page = new PDPage(PDRectangle.LETTER);
                doc.addPage(page);

                // write image to a temporary PNG file (PDFBox needs an InputStream/file)
                File tmp = File.createTempFile("barcode-", ".png");
                ImageIO.write(img, "png", tmp);
                PDImageXObject pdImage = PDImageXObject.createFromFileByContent(tmp, doc);

                try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                    float pageW = page.getMediaBox().getWidth();
                    float pageH = page.getMediaBox().getHeight();
                    float imgW = pdImage.getWidth();
                    float imgH = pdImage.getHeight();

                    // scale image to fit width with margin
                    float scale = Math.min((pageW - 72) / imgW, (pageH - 144) / imgH);
                    float drawW = imgW * scale;
                    float drawH = imgH * scale;

                    float x = (pageW - drawW) / 2;
                    float y = (pageH - drawH) / 2;

                    cs.drawImage(pdImage, x, y, drawW, drawH);
                } finally {
                    tmp.delete();
                }
            }
            doc.save(pdfPath);
        } catch (IOException ex) {
            throw new RuntimeException("Failed to create PDF labels", ex);
        }
    }
}
