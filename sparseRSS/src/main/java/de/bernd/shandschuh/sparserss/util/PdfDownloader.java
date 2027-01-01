package de.bernd.shandschuh.sparserss.util;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

public final class PdfDownloader {

	private static final int BUFFER_SIZE = 8192;

	private PdfDownloader() {
	}

	public static File ensureCached(Context context, String entryId, String url) throws IOException {
		if (PdfCache.isCached(context, entryId)) {
			return PdfCache.fileForEntry(context, entryId);
		}

		File tempFile = PdfCache.tempFileForEntry(context, entryId);
		File pdfFile = PdfCache.fileForEntry(context, entryId);
		if (tempFile == null || pdfFile == null) {
			throw new IOException("PDF cache folder is unavailable");
		}

		try {
			downloadToTemp(url, tempFile);
			if (pdfFile.exists() && !pdfFile.delete()) {
				throw new IOException("Could not replace cached PDF");
			}
			if (!tempFile.renameTo(pdfFile)) {
				throw new IOException("Could not store cached PDF");
			}
			return pdfFile;
		} catch (IOException e) {
			deleteQuietly(tempFile);
			throw e;
		} catch (RuntimeException e) {
			deleteQuietly(tempFile);
			throw e;
		}
	}

	private static void downloadToTemp(String url, File tempFile) throws IOException {
		OkHttpClient client = Diagnostics.instrumentedClientBuilder().build();
		Request request = new Request.Builder().url(url)
				.header("User-agent", "Mozilla/5.0 (compatible) AppleWebKit Chrome Safari")
				.addHeader("accept", "*/*")
				.build();
		Response response = client.newCall(request).execute();
		try {
			if (!response.isSuccessful()) {
				throw new IOException("HTTP " + response.code());
			}
			String contentType = response.header("Content-Type");
			if (contentType != null && contentType.length() > 0
					&& !PdfLinks.isPdfContentType(contentType)
					&& !PdfLinks.isPdfUrl(url)) {
				throw new IOException("Response is not a PDF");
			}
			ResponseBody body = response.body();
			if (body == null) {
				throw new IOException("Empty PDF response");
			}
			writeBody(body.byteStream(), tempFile);
		} finally {
			response.close();
		}
	}

	private static void writeBody(InputStream input, File tempFile) throws IOException {
		FileOutputStream output = null;
		try {
			output = new FileOutputStream(tempFile);
			byte[] buffer = new byte[BUFFER_SIZE];
			int read;
			while ((read = input.read(buffer)) != -1) {
				output.write(buffer, 0, read);
			}
			output.flush();
		} finally {
			if (output != null) {
				output.close();
			}
			input.close();
		}
	}

	private static void deleteQuietly(File file) {
		if (file != null && file.exists()) {
			file.delete();
		}
	}
}
