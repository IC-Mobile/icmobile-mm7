package net.instantcom.mm7;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.util.Base64;

import org.apache.commons.codec.binary.Base64OutputStream;
import org.junit.Test;

import com.sun.mail.util.BASE64EncoderStream;

/**
 * The base64 body of a binary part must decode back to the original bytes, including the
 * last partial 3-byte group and its '=' padding, and must leave the multipart stream open.
 */
public class BinaryContentBase64Test {

	@Test
	public void commonsCodecEncodesWholePayload() throws Exception {
		assertRoundTrip(Base64OutputStream.class);
	}

	@Test
	public void javaxMailEncodesWholePayload() throws Exception {
		assertRoundTrip(BASE64EncoderStream.class);
	}

	private static void assertRoundTrip(Class<? extends OutputStream> encoder) throws Exception {
		// 70 = 23 full groups + 1 byte; 1..5 cover 0, 1 and 2 trailing bytes.
		for (int len : new int[] { 1, 2, 3, 4, 5, 70, 4096 }) {
			byte[] data = new byte[len];
			for (int i = 0; i < len; i++) {
				data[i] = (byte) (i * 31 + 7);
			}
			MM7Context ctx = new MM7Context();
			ctx.setBase64OutputStream(encoder);

			BinaryContent c = new BinaryContent("image/png", new ByteArrayInputStream(data));
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			c.writeTo(out, "c1", ctx);
			out.write("\r\n--END".getBytes("ISO-8859-1")); // multipart stream must still be writable

			String s = out.toString("ISO-8859-1");
			assertTrue(encoder.getSimpleName() + " len=" + len, s.endsWith("\r\n--END"));
			String body = s.substring(s.indexOf("\r\n\r\n") + 4, s.length() - "\r\n--END".length());
			byte[] decoded = Base64.getMimeDecoder().decode(body.trim());
			assertArrayEquals(encoder.getSimpleName() + " len=" + len, data, decoded);
		}
	}
}
