/*
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS HEADER.
 *
 * Copyright (c) 2007-2014 InstantCom Ltd. All rights reserved.
 *
 * The contents of this file are subject to the terms of either the GNU
 * General Public License Version 2 only ("GPL") or the Common Development
 * and Distribution License("CDDL") (collectively, the "License").  You
 * may not use this file except in compliance with the License.  You can
 * obtain a copy of the License at
 * https://raw.github.com/vnesek/instantcom-mm7/master/LICENSE.txt
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * When distributing the software, include this License Header Notice in each
 * file and include the License file at appropriate location.
 */

package net.instantcom.mm7;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 *
 * Base class for MMSC implementations. URL connection to connect
 * to MMSC is customizable. Use {@link MM7Context} to configure message
 * serialization/deserialization.
 */
public abstract class MMSCBase implements MMSC {

	public MMSCBase(String url) {
		setUrl(url);
	}

	@Override
	public SubmitRsp submit(SubmitReq submitReq) throws MM7Error {
		MM7Response rsp = post(submitReq);
		if (!(rsp instanceof SubmitRsp)) {
			// Error
			throw new MM7Error(rsp.toString());
		}
		return (SubmitRsp) rsp;
	}

	/**
	 * Posts the request and parses the reply.
	 * <p>
	 * Connection reuse: {@link HttpURLConnection} keeps a JVM-wide keep-alive
	 * pool per host (size: {@code -Dhttp.maxConnections}, default 5). A socket
	 * goes back to that pool only if the response body is fully read and the
	 * stream closed <i>without</i> calling {@code disconnect()}. So on success we
	 * drain + close and leave the socket pooled; on any failure we
	 * {@code disconnect()} so a broken connection is never reused.
	 */
	private MM7Response post(MM7Request request) throws MM7Error {
		HttpURLConnection conn = null;
		boolean reusable = false;
		try {
			final MM7Context ctx = getContext();
			final URL u = new URL(getUrl());
			conn = getHttpURLConnection(u);

			conn.setDoInput(true);
			conn.setDoOutput(true);
			conn.setUseCaches(false);
			conn.setConnectTimeout(ctx.getConnectTimeout());
			conn.setReadTimeout(ctx.getReadTimeout());

			conn.setRequestMethod("POST");
			conn.setRequestProperty("Content-Type", request.getSoapContentType());
			conn.setRequestProperty("User-Agent", ctx.getUserAgent());
			conn.setRequestProperty("Accept", "*/*");
			conn.setRequestProperty("SOAPAction", "\"\"");

			// HTTP Basic authorization
			if (ctx.getUsername() != null) {
				String authString = ctx.getUsername() + ':' + ctx.getPassword();
				String encoding3 = Base64.getEncoder().encodeToString(
						authString.getBytes(StandardCharsets.UTF_8));
				conn.setRequestProperty("Authorization", "Basic " + encoding3);

			}

			final OutputStream out = conn.getOutputStream();
			try {
				MM7Message.save(request, out, ctx);
			} finally {
				out.flush();
				out.close();
			}

			String contentType = conn.getContentType();
			if (contentType != null && (contentType.startsWith("text/xml") || contentType.startsWith("multipart/"))) {
				InputStream in;
				try {
					in = conn.getInputStream();
				} catch (IOException e) {
					if (conn.getResponseCode() >= 400) {
						in = conn.getErrorStream();
					} else {
						throw e;
					}
				}
				try {
					// parsers may close the stream themselves; shield it so we can drain it below
					return (MM7Response) MM7Message.load(new NonClosingInputStream(in), contentType, getContext());
				} finally {
					reusable = drainAndClose(in);
				}
			} else {
				throw new MM7Error("unexpected content type: " + contentType + ", status: " + //
						conn.getResponseCode() + " " + conn.getResponseMessage() + ", content: " + //
						conn.getContent());
			}
		} catch (IOException ioe) {
			reusable = false;
			throw new MM7Error("IO error: " + ioe.getMessage(), ioe);
		} finally {
			if (conn != null && !reusable) {
				conn.disconnect();
			}
		}
	}

	/** Reads the rest of the body and closes it; true if the connection can go back to the pool. */
	private static boolean drainAndClose(InputStream in) {
		if (in == null) {
			return false;
		}
		try (InputStream body = in) {
			byte[] buf = new byte[8192];
			while (body.read(buf) != -1) {
				// discard
			}
			return true;
		} catch (IOException e) {
			return false;
		}
	}

	private static final class NonClosingInputStream extends java.io.FilterInputStream {
		NonClosingInputStream(InputStream in) {
			super(in);
		}

		@Override
		public void close() {
			// owner (post) drains and closes the real stream
		}
	}

	protected abstract HttpURLConnection getHttpURLConnection(URL u) throws IOException;

	public String getUrl() {
		return url;
	}

	public void setUrl(String url) {
		this.url = url;
	}

	public void setContext(MM7Context context) {
		this.context = context;
	}

	@Override
	public MM7Context getContext() {
		if (context == null) {
			context = new MM7Context();
		}
		return context;
	}

	private String url;
	private MM7Context context;
}
