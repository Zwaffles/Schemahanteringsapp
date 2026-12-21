package se.ltu.grupp10.schema.timeedit;


import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;

@Component
public class RestClientTimeEditKlient implements TimeEditKlient {

    private final RestClient restClient;

    public RestClientTimeEditKlient(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    @Override
    public String hamtaJson(String url) {
        URI uri = valideraUrl(url);
        try {
            return restClient.get()
                    .uri(uri)
                    .retrieve()
                    .body(String.class);
        } catch (RestClientException ex) {
            throw new TimeEditException("Kunde inte hämta data från TimeEdit-URL: " + url, ex);
        }
    }

    protected URI valideraUrl(String url) {
        if (url == null || url.isBlank()) {
            throw new TimeEditException("TimeEdit-URL får inte vara tom.");
        }
        try {
            URI uri = URI.create(url.trim());
            String scheme = uri.getScheme();
            if (uri.getHost() == null || (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme))) {
                throw new TimeEditException("Ogiltig TimeEdit-URL: " + url);
            }
            return normaliseraTillJsonUri(uri);
        } catch (IllegalArgumentException ex) {
            throw new TimeEditException("Ogiltig TimeEdit-URL: " + url, ex);
        }
    }

    private URI normaliseraTillJsonUri(URI uri) {
    String path = uri.getRawPath();
    if (path == null || !path.endsWith(".html")) {
        return uri;
    }
    String nyPath = path.substring(0, path.length() - ".html".length()) + ".json";
    try {
        return new URI(
                uri.getScheme(),
                uri.getRawAuthority(),
                nyPath,
                uri.getRawQuery(),
                uri.getRawFragment()
        );
    } catch (java.net.URISyntaxException ex) {
        throw new TimeEditException("Kunde inte omvandla TimeEdit-URL till JSON: " + uri, ex);
    }
    }
}