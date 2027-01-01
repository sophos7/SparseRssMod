package de.jetwick.snacktory;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;

import org.junit.Test;

import de.bernd.shandschuh.sparserss.util.PdfLinks;

public class HtmlFetcherContentTypeTest {

	@Test
	public void fetchRecordsPdfContentType() throws Exception {
		final ServerSocket server = new ServerSocket(0);
		Thread responder = new Thread(new Runnable() {
			@Override
			public void run() {
				try {
					Socket socket = server.accept();
					try {
						BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
						String line;
						while ((line = in.readLine()) != null && line.length() > 0) {
							// Drain request headers.
						}
						byte[] body = "%PDF-1.4 fake".getBytes("UTF-8");
						String headers = "HTTP/1.1 200 OK\r\n"
								+ "Content-Type: application/pdf\r\n"
								+ "Content-Length: " + body.length + "\r\n"
								+ "Connection: close\r\n"
								+ "\r\n";
						OutputStream out = socket.getOutputStream();
						out.write(headers.getBytes("UTF-8"));
						out.write(body);
						out.flush();
					} finally {
						socket.close();
					}
				} catch (Exception e) {
					throw new RuntimeException(e);
				}
			}
		});
		responder.start();
		try {
			String url = "http://127.0.0.1:" + server.getLocalPort() + "/article";
			HtmlFetcher fetcher = new HtmlFetcher();
			fetcher.fetchAsString(url, 5000);
			assertEquals("application/pdf", fetcher.getLastContentType());
			assertTrue(PdfLinks.isPdfContentType(fetcher.getLastContentType()));
		} finally {
			server.close();
			responder.join(5000);
		}
	}
}
