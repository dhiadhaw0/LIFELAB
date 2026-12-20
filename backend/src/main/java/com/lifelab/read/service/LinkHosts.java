package com.lifelab.read.service;

import java.net.URI;

/** Display name of a saved link's site: the host without a leading "www.". Never touches the network. */
public final class LinkHosts {

    private LinkHosts() {
    }

    public static String of(String url) {
        String h = URI.create(url).getHost();
        if (h == null) {
            return url;
        }
        return h.startsWith("www.") ? h.substring(4) : h;
    }
}
