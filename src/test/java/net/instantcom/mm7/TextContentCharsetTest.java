package net.instantcom.mm7;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import org.junit.Test;

public class TextContentCharsetTest {

	private static final String TEXT = "héllo ñ 😀";

	@Test
	public void declaredCharsetIsUsed() {
		assertEquals(TEXT, TextContent.decode(TEXT.getBytes(StandardCharsets.UTF_8), "utf-8"));
		assertEquals("héllo", TextContent.decode("héllo".getBytes(StandardCharsets.ISO_8859_1), "iso-8859-1"));
	}

	@Test
	public void noCharset_validUtf8_isDecodedAsUtf8() {
		assertEquals(TEXT, TextContent.decode(TEXT.getBytes(StandardCharsets.UTF_8), null));
	}

	@Test
	public void noCharset_notUtf8_fallsBackToLatin1() {
		// 0xE9 alone is invalid UTF-8 -> Latin-1 'é'
		assertEquals("héllo", TextContent.decode("héllo".getBytes(StandardCharsets.ISO_8859_1), null));
	}

	@Test
	public void unknownCharset_fallsBackToDetection() {
		assertEquals(TEXT, TextContent.decode(TEXT.getBytes(StandardCharsets.UTF_8), "x-bogus"));
	}

	@Test
	public void writtenHeaderAlwaysSaysUtf8() throws Exception {
		assertHeader("text/plain", "text/plain; charset=\"utf-8\"");
		assertHeader("text/plain; charset=iso-8859-1", "text/plain; charset=\"utf-8\"");
		assertHeader("text/plain; charset=\"windows-1252\"; name=a.txt", "text/plain; name=a.txt; charset=\"utf-8\"");
		assertHeader("text/plain; Charset=US-ASCII", "text/plain; charset=\"utf-8\"");
	}

	private static void assertHeader(String original, String expected) throws Exception {
		TextContent t = new TextContent(TEXT);
		t.setContentType(original);
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		t.writeTo(out, "c1", new MM7Context());
		String written = out.toString("UTF-8");
		assertTrue(written, written.contains("Content-Type: " + expected + "\r\n"));
		assertTrue(written, written.endsWith(TEXT));
	}
}
