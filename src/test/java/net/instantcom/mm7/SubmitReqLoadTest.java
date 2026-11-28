package net.instantcom.mm7;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import org.junit.Test;

/**
 * SubmitReq must survive load -> save so a relay can forward it unchanged.
 */
public class SubmitReqLoadTest {

	private static final String NS = "http://www.3gpp.org/ftp/Specs/archive/23_series/23.140/schema/REL-6-MM7-1-4";

	@Test
	public void loadsSenderRecipientsAndFields() throws Exception {
		String xml = "<env:Envelope xmlns:env=\"http://schemas.xmlsoap.org/soap/envelope/\">"
				+ "<env:Header><mm7:TransactionID xmlns:mm7=\"" + NS + "\">tx1</mm7:TransactionID></env:Header>"
				+ "<env:Body><SubmitReq xmlns=\"" + NS + "\">"
				+ "<MM7Version>6.8.0</MM7Version>"
				+ "<SenderIdentification><VASPID>vasp</VASPID><VASID>vas</VASID>"
				+ "<SenderAddress><ShortCode>767426</ShortCode></SenderAddress></SenderIdentification>"
				+ "<Recipients><To><Number>+15550001</Number></To><Bcc><RFC2822Address>a@b.com</RFC2822Address></Bcc></Recipients>"
				+ "<DeliveryReport>true</DeliveryReport>"
				+ "<Priority>High</Priority>"
				+ "<Subject>hi</Subject>"
				+ "</SubmitReq></env:Body></env:Envelope>";

		SubmitReq req = (SubmitReq) MM7Message.load(
				new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)), "text/xml", new MM7Context());

		assertEquals("vasp", req.getVaspId());
		assertEquals("vas", req.getVasId());
		assertNotNull(req.getSenderAddress());
		assertEquals("767426", req.getSenderAddress().getAddress());
		assertEquals(Address.AddressType.SHORT_CODE, req.getSenderAddress().getAddressType());
		assertEquals(2, req.getRecipients().size());
		assertEquals(Address.RecipientType.TO, req.getRecipients().get(0).getRecipientType());
		assertEquals(Address.RecipientType.BCC, req.getRecipients().get(1).getRecipientType());
		assertEquals(Boolean.TRUE, req.getDeliveryReport());
		assertEquals(Priority.HIGH, req.getPriority());
		assertEquals("hi", req.getSubject());

		// re-serialize: sender and recipients must be present in the forwarded message
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		MM7Message.save(req, out, new MM7Context());
		String saved = out.toString("UTF-8");
		assertContains(saved, "<ShortCode>767426</ShortCode>");
		assertContains(saved, "<Number>+15550001</Number>");
		assertContains(saved, "<RFC2822Address>a@b.com</RFC2822Address>");
		assertContains(saved, "<Subject>hi</Subject>");
	}

	private static void assertContains(String haystack, String needle) {
		if (!haystack.replaceAll("<(/?)\\w+:", "<$1").contains(needle)) {
			throw new AssertionError("expected to find " + needle + " in:\n" + haystack);
		}
	}
}
