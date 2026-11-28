package net.instantcom.mm7;

import javax.net.ssl.*;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.SecureRandom;
import java.util.List;

/**
 * <p>
 * secured MMSC implementation with https connection using {@link X509TrustManager}
 * </p>
 * Created by bardug on 6/27/2016.
 *
 * @deprecated <b>Insecure — do not use.</b> Constructing this class replaces the
 *             JVM-wide defaults of {@link HttpsURLConnection}: it installs a
 *             custom trust manager and a hostname verifier that accepts
 *             <i>any</i> hostname. This weakens every HTTPS call made through
 *             {@code HttpsURLConnection} in the whole application, not just MM7.
 *             Use {@link BasicMMSC} with an {@code https://} URL instead; it uses
 *             Java's standard certificate and hostname checks. To trust a
 *             private CA, add it to a truststore
 *             ({@code -Djavax.net.ssl.trustStore=...}) rather than disabling
 *             verification.
 */
@Deprecated
public class X509SecureMMSC extends MMSCBase {

    private static final java.util.logging.Logger LOG =
            java.util.logging.Logger.getLogger(X509SecureMMSC.class.getName());

    /**
     * @deprecated see class documentation: disables HTTPS hostname
     *             verification JVM-wide. Use {@link BasicMMSC}.
     */
    @Deprecated
    public X509SecureMMSC(String url, List<String> trustedHosts) {
        super(url);
        LOG.warning("X509SecureMMSC is deprecated and insecure: it disables HTTPS hostname verification "
                + "for the entire JVM. Use BasicMMSC with an https:// URL instead.");
        initSsl(trustedHosts);
    }

    @Override
    protected HttpURLConnection getHttpURLConnection(URL u) throws IOException {
        return (HttpsURLConnection) u.openConnection();
    }

    private void initSsl(List<String> trustedHosts) {
        try {
            SSLContext context = SSLContext.getInstance(X509TrustManagerImpl.TLS_PROTOCOL);
            context.init(null, new TrustManager[]{new X509TrustManagerImpl(trustedHosts)}, new SecureRandom());
            HttpsURLConnection.setDefaultSSLSocketFactory(context.getSocketFactory());
            HttpsURLConnection.setDefaultHostnameVerifier(new HostnameVerifier() {
                public boolean verify(String hostname, SSLSession session) {
                    return true;
                }
            });
        } catch (Exception e) {
            throw new RuntimeException("failed to init SSL", e);
        }
    }
}
