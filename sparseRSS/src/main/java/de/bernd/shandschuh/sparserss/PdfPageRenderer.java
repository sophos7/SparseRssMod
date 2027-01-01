package de.bernd.shandschuh.sparserss;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.os.ParcelFileDescriptor;

import java.io.Closeable;
import java.io.File;
import java.io.IOException;

import de.bernd.shandschuh.sparserss.util.PdfPageWindow;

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

	/**
	 * Returns {@code {width, height}} in PDF points. Opens and closes one page.
	 */
	public int[] getPageSize(int index) {
		PdfRenderer.Page page = pdfRenderer.openPage(index);
		try {
			return new int[] { page.getWidth(), page.getHeight() };
		} finally {
			page.close();
		}
	}

	public Bitmap renderPage(int index, int targetWidth) {
		PdfRenderer.Page page = pdfRenderer.openPage(index);
		Bitmap bitmap = null;
		try {
			int width = Math.max(1, targetWidth);
			int height = PdfPageWindow.pageHeight(page.getWidth(), page.getHeight(), width);
			bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
			bitmap.eraseColor(Color.WHITE);
			page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
			Bitmap rendered = bitmap;
			bitmap = null;
			return rendered;
		} catch (RuntimeException e) {
			recycleFailedBitmap(bitmap);
			throw e;
		} catch (Error e) {
			recycleFailedBitmap(bitmap);
			throw e;
		} finally {
			page.close();
		}
	}

	private static void recycleFailedBitmap(Bitmap bitmap) {
		if (bitmap != null && !bitmap.isRecycled()) {
			bitmap.recycle();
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
