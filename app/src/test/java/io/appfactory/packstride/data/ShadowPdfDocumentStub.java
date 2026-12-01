package io.appfactory.packstride.data;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.pdf.PdfDocument;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;
import org.robolectric.util.ReflectionHelpers;

@Implements(PdfDocument.class)
public class ShadowPdfDocumentStub {
    private Bitmap activeBitmap;

    @Implementation
    public void __constructor__() {
        // No-op constructor stub for JVM Robolectric tests
    }

    @Implementation
    public PdfDocument.Page startPage(PdfDocument.PageInfo pageInfo) {
        activeBitmap =
                Bitmap.createBitmap(
                        pageInfo.getPageWidth(),
                        pageInfo.getPageHeight(),
                        Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(activeBitmap);
        return ReflectionHelpers.callConstructor(
                PdfDocument.Page.class,
                ReflectionHelpers.ClassParameter.from(Canvas.class, canvas),
                ReflectionHelpers.ClassParameter.from(PdfDocument.PageInfo.class, pageInfo));
    }

    @Implementation
    public void finishPage(PdfDocument.Page page) {
        if (activeBitmap != null) {
            activeBitmap.recycle();
            activeBitmap = null;
        }
    }

    @Implementation
    public void writeTo(OutputStream out) throws IOException {
        out.write("%PDF-1.4\n%%EOF\n".getBytes(StandardCharsets.UTF_8));
    }

    @Implementation
    public void close() {
        if (activeBitmap != null) {
            activeBitmap.recycle();
            activeBitmap = null;
        }
    }
}
