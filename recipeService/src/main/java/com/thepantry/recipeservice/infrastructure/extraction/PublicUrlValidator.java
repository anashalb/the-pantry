package com.thepantry.recipeservice.infrastructure.extraction;

import com.thepantry.recipeservice.application.recipes.importRecipeFromUrl.InvalidRecipeUrlException;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;

/**
 * Guards server-side fetches against SSRF: only http(s) URLs whose host resolves
 * exclusively to public addresses are accepted.
 */
final class PublicUrlValidator {

    private PublicUrlValidator() {
    }

    static URI validate(String url) throws InvalidRecipeUrlException {
        if (url == null || url.isBlank()) {
            throw new InvalidRecipeUrlException("A URL is required");
        }

        URI uri;
        try {
            uri = URI.create(url.trim());
        } catch (IllegalArgumentException e) {
            throw new InvalidRecipeUrlException("The URL is not valid");
        }

        return validate(uri);
    }

    static URI validate(URI uri) throws InvalidRecipeUrlException {
        String scheme = uri.getScheme();
        if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
            throw new InvalidRecipeUrlException("Only http and https URLs can be imported");
        }

        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new InvalidRecipeUrlException("The URL is not valid");
        }

        InetAddress[] addresses;
        try {
            addresses = InetAddress.getAllByName(host);
        } catch (UnknownHostException e) {
            throw new InvalidRecipeUrlException("The URL's host could not be found");
        }

        for (InetAddress address : addresses) {
            if (!isPublic(address)) {
                throw new InvalidRecipeUrlException("The URL points to an address that cannot be imported from");
            }
        }

        return uri;
    }

    private static boolean isPublic(InetAddress address) {
        if (address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return false;
        }

        byte[] bytes = address.getAddress();
        if (address instanceof Inet4Address) {
            int first = bytes[0] & 0xFF;
            int second = bytes[1] & 0xFF;
            // 0.0.0.0/8 and carrier-grade NAT 100.64.0.0/10
            return first != 0 && !(first == 100 && second >= 64 && second <= 127);
        }
        if (address instanceof Inet6Address) {
            // Unique local addresses fc00::/7
            return (bytes[0] & 0xFE) != 0xFC;
        }
        return true;
    }
}
