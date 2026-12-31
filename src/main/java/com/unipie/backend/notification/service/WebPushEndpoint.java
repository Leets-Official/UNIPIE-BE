package com.unipie.backend.notification.service;

import com.unipie.backend.error.ApiError;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;

final class WebPushEndpoint {
    private static final int IPV4_BYTE_LENGTH = 4;

    private WebPushEndpoint() {}

    static void validate(String endpoint) {
        try {
            URI uri = URI.create(endpoint);
            String host = uri.getHost();
            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || host == null
                    || uri.getUserInfo() != null
                    || uri.getFragment() != null) {
                throw ApiError.INVALID_INPUT_VALUE.exception();
            }
            for (InetAddress address : InetAddress.getAllByName(host)) {
                if (!isPublic(address)) {
                    throw ApiError.INVALID_INPUT_VALUE.exception();
                }
            }
        } catch (IllegalArgumentException | UnknownHostException exception) {
            throw ApiError.INVALID_INPUT_VALUE.exception();
        }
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
        int first = Byte.toUnsignedInt(bytes[0]);
        int second = Byte.toUnsignedInt(bytes[1]);
        if (bytes.length == IPV4_BYTE_LENGTH) {
            return first != 0
                    && first < 224
                    && !(first == 100 && second >= 64 && second <= 127)
                    && !(first == 198 && (second == 18 || second == 19));
        }
        return (first & 0xe0) == 0x20;
    }
}
