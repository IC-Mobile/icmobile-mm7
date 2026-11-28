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

import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

public class TextContent extends BasicContent {

	private static final Pattern CHARSET_PARAM = Pattern.compile("(?i);\\s*charset\\s*=\\s*(\"[^\"]*\"|[^;\\s]*)");

	/**
	 * Decodes a text part. Uses the declared charset when present and known.
	 * Without one (or with an unknown one), tries strict UTF-8 first and falls
	 * back to ISO-8859-1 only if the bytes are not valid UTF-8. Plain ASCII
	 * decodes identically either way.
	 */
	public static String decode(byte[] data, String charset) {
		if (charset != null) {
			try {
				return new String(data, Charset.forName(charset.trim()));
			} catch (IllegalArgumentException unknownCharset) {
				// fall through to detection
			}
		}
		try {
			return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
					.onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(data)).toString();
		} catch (CharacterCodingException notUtf8) {
			return new String(data, StandardCharsets.ISO_8859_1);
		}
	}

	/**
	 * The Content-Type written for this part: the original type with its charset
	 * replaced by utf-8, because {@link #writeTo} always writes UTF-8 bytes.
	 */
	String getContentTypeForWrite() {
		String type = getContentType();
		if (type == null || type.trim().isEmpty()) {
			return "text/plain; charset=\"utf-8\"";
		}
		return CHARSET_PARAM.matcher(type).replaceAll("") + "; charset=\"utf-8\"";
	}

	public TextContent() {
		this("");
	}

	public TextContent(String text) {
		setText(text);
		setContentType("text/plain; charset=\"utf-8\"");
	}

	public String getText() {
		return text;
	}

	public void setText(String text) {
		this.text = text;
	}

	@Override
	public void writeTo(OutputStream out, String contentId, MM7Context ctx) throws IOException {
		if (contentId == null) {
			contentId = getContentId();
		}
		StringBuilder b = new StringBuilder();
		b.append("\r\nContent-Type: ");
		b.append(getContentTypeForWrite()); // header charset always matches the UTF-8 bytes below
		if (contentId != null) {
			b.append("\r\nContent-ID: <" + contentId + ">");
		}
		b.append("\r\n\r\n");
		out.write(b.toString().getBytes(StandardCharsets.ISO_8859_1));
		out.write(text.getBytes(StandardCharsets.UTF_8));
	}

	/** Length in bytes as written (UTF-8), not in characters. */
	@Override
	public int getContentLength() {
		return text.getBytes(StandardCharsets.UTF_8).length;
	}

	private String text;
}
