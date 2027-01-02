package com.unipie.backend.notification.service;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
final class WebPushEndpoint {
    private static final int IPV4_BYTE_LENGTH = 4;
    private static final int IPV4_MULTICAST_START = 224;
    private static final int SHARED_ADDRESS_FIRST_OCTET = 100;
    private static final int SHARED_ADDRESS_SECOND_OCTET_MIN = 64;
    private static final int SHARED_ADDRESS_SECOND_OCTET_MAX = 127;
    private static final int BENCHMARK_FIRST_OCTET = 198;
    private static final int BENCHMARK_SECOND_OCTET_MIN = 18;
    private static final int BENCHMARK_SECOND_OCTET_MAX = 19;
    private static final int IPV6_GLOBAL_UNICAST_MASK = 0xe0;
    private static final int IPV6_GLOBAL_UNICAST_PREFIX = 0x20;

    private final HostResolver hostResolver;

    @Autowired
    WebPushEndpoint() {
        this(host -> List.of(InetAddress.getAllByName(host)));
    }

    WebPushEndpoint(HostResolver hostResolver) {
        this.hostResolver = hostResolver;
    }

    boolean isAllowed(String endpoint) {
        if (endpoint == null) {
            return false;
        }
        try {
            URI uri = URI.create(endpoint);
            String host = uri.getHost();
            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || host == null
                    || uri.getUserInfo() != null
                    || uri.getFragment() != null) {
                return false;
            }
            var addresses = hostResolver.resolve(host);
            if (addresses.isEmpty()) {
                return false;
            }
            for (InetAddress address : addresses) {
                if (!isPublic(address)) {
                    return false;
                }
            }
            return true;
        } catch (IllegalArgumentException | UnknownHostException exception) {
            return false;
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
                    && first < IPV4_MULTICAST_START
                    && !(first == SHARED_ADDRESS_FIRST_OCTET
                            && second >= SHARED_ADDRESS_SECOND_OCTET_MIN
                            && second <= SHARED_ADDRESS_SECOND_OCTET_MAX)
                    && !(first == BENCHMARK_FIRST_OCTET
                            && second >= BENCHMARK_SECOND_OCTET_MIN
                            && second <= BENCHMARK_SECOND_OCTET_MAX);
        }
        return (first & IPV6_GLOBAL_UNICAST_MASK) == IPV6_GLOBAL_UNICAST_PREFIX;
    }

    @FunctionalInterface
    interface HostResolver {
        List<InetAddress> resolve(String host) throws UnknownHostException;
    }
}
