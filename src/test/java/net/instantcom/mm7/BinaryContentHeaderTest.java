package net.instantcom.mm7;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import org.junit.Test;

public class BinaryContentHeaderTest {

	@Test
	public void nameAddedOnceAndQuoted_whenTypeHasNone() throws Exception {
		String h = headers("image/jpeg", "photo.jpg");
		assertTrue(h, h.contains("Content-Type: image/jpeg; name=\"photo.jpg\"\r\n"));
		assertTrue(h, h.contains("Content-Disposition: attachment; filename=\"photo.jpg\"\r\n"));
		assertTrue(h, h.contains("Content-Location: photo.jpg\r\n"));
	}

	@Test
	public void existingNameParam_isNotDuplicated() throws Exception {
		String h = headers("image/jpeg; name=\"DCIM_11.jpg\"", "DCIM_11.jpg");
		assertEquals(h, 1, count(h.toLowerCase(), "name=\"dcim_11.jpg\"") - count(h.toLowerCase(), "filename=\"dcim_11.jpg\""));
		assertTrue(h, h.contains("Content-Type: image/jpeg; name=\"DCIM_11.jpg\"\r\n"));
	}

	@Test
	public void filenameWithSpacesAndQuotes_isQuotedAndEscaped() throws Exception {
		String h = headers("image/png", "my \"best\" photo.png");
		assertTrue(h, h.contains("filename=\"my \\\"best\\\" photo.png\"\r\n"));
	}

	@Test
	public void crlfInLocation_cannotInjectHeaders() throws Exception {
		String h = headers("image/png", "a.png\r\nX-Evil: 1");
		assertFalse(h, h.contains("\r\nX-Evil"));
	}

	@Test
	public void noOrEmptyLocation_writesNoNameOrDisposition() throws Exception {
		for (String loc : new String[] { null, "", "  " }) {
			String h = headers("image/png", loc);
			assertFalse(h, h.contains("name="));
			assertFalse(h, h.contains("Content-Disposition"));
			assertFalse(h, h.contains("Content-Location"));
		}
	}

	private static String headers(String type, String location) throws Exception {
		BinaryContent c = new BinaryContent(type, new ByteArrayInputStream(new byte[] { 1, 2, 3 }));
		c.setContentLocation(location);
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		c.writeTo(out, "c1", new MM7Context());
		String s = out.toString("ISO-8859-1");
		return s.substring(0, s.indexOf("\r\n\r\n") + 2);
	}

	private static int count(String s, String sub) {
		int n = 0;
		for (int i = s.indexOf(sub); i >= 0; i = s.indexOf(sub, i + 1)) {
			n++;
		}
		return n;
	}
}
