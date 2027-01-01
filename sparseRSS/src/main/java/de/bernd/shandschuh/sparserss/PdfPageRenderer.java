package de.bernd.shandschuh.sparserss;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.os.ParcelFileDescriptor;

import java.io.Closeable;
import java.io.File;
import java.io.IOException;

public class PdfPageRenderer implements Closeable {

	private ParcelFileDescriptor parcelFileDescriptor;
	private PdfRenderer pdfRenderer;

	public PdfPageRenderer(File file) throws IOException {
		parcelFileDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
		try {
			pdfRenderer = new PdfRenderer(parcelFileDescriptor);
		} catch (IOException e) {
			close();
			throw e;
		} catch (RuntimeException e) {
			close();
			throw e;
		}
	}

	public int getPageCount() {
		return pdfRenderer.getPageCount();
	}

	public Bitmap renderPage(int index, int targetWidth) {
		PdfRenderer.Page page = pdfRenderer.openPage(index);
		try {
			int width = Math.max(1, targetWidth);
			int height = Math.max(1, (int) ((long) page.getHeight() * width / Math.max(1, page.getWidth())));
			Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
			bitmap.eraseColor(Color.WHITE);
			page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
			return bitmap;
		} finally {
			page.close();
		}
	}

	@Override
	public void close() {
		if (pdfRenderer != null) {
			pdfRenderer.close();
			pdfRenderer = null;
		}
		if (parcelFileDescriptor != null) {
			try {
				parcelFileDescriptor.close();
			} catch (IOException ignored) {
			}
			parcelFileDescriptor = null;
		}
	}
}
