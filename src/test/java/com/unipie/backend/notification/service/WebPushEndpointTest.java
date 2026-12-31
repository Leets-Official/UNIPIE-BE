package com.unipie.backend.notification.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WebPushEndpointTest {

    @Test
    void allowsHttpsEndpointsResolvingOnlyToPublicAddresses() throws Exception {
        var validator = validatorWith(Map.of(
                "fcm.googleapis.com", List.of(InetAddress.getByName("142.250.196.14")),
                "push.example.com", List.of(InetAddress.getByName("2001:4860:4860::8888"))));

        assertThat(validator.isAllowed("https://fcm.googleapis.com/fcm/send/token-1"))
                .isTrue();
        assertThat(validator.isAllowed("https://push.example.com/sub/123")).isTrue();
    }

    @Test
    void rejectsMalformedOrUnsafeUriStructures() throws Exception {
        var validator = validatorWith(Map.of("push.example.com", List.of(InetAddress.getByName("142.250.196.14"))));

        assertThat(validator.isAllowed("http://push.example.com/sub")).isFalse();
        assertThat(validator.isAllowed("https://user:pass@push.example.com/sub"))
                .isFalse();
        assertThat(validator.isAllowed("https://push.example.com/sub#frag")).isFalse();
        assertThat(validator.isAllowed("https:///no-host")).isFalse();
        assertThat(validator.isAllowed("not a uri")).isFalse();
    }

    @Test
    void rejectsPrivateReservedAndUnknownHosts() throws Exception {
        var validator = validatorWith(Map.of(
                "loopback.test", List.of(InetAddress.getByName("127.0.0.1")),
                "private.test", List.of(InetAddress.getByName("10.0.0.5")),
                "cgnat.test", List.of(InetAddress.getByName("100.64.0.1")),
                "benchmark.test", List.of(InetAddress.getByName("198.18.0.1")),
                "multicast.test", List.of(InetAddress.getByName("224.0.0.1")),
                "zero.test", List.of(InetAddress.getByName("0.0.0.0")),
                "ipv6-loopback.test", List.of(InetAddress.getByName("::1")),
                "ipv6-ula.test", List.of(InetAddress.getByName("fc00::1")),
                "mixed.test", List.of(InetAddress.getByName("142.250.196.14"), InetAddress.getByName("192.168.1.10"))));

        assertThat(validator.isAllowed("https://loopback.test/sub")).isFalse();
        assertThat(validator.isAllowed("https://private.test/sub")).isFalse();
        assertThat(validator.isAllowed("https://cgnat.test/sub")).isFalse();
        assertThat(validator.isAllowed("https://benchmark.test/sub")).isFalse();
        assertThat(validator.isAllowed("https://multicast.test/sub")).isFalse();
        assertThat(validator.isAllowed("https://zero.test/sub")).isFalse();
        assertThat(validator.isAllowed("https://ipv6-loopback.test/sub")).isFalse();
        assertThat(validator.isAllowed("https://ipv6-ula.test/sub")).isFalse();
        assertThat(validator.isAllowed("https://mixed.test/sub")).isFalse();
        assertThat(validator.isAllowed("https://unknown.test/sub")).isFalse();
    }

    private static WebPushEndpoint validatorWith(Map<String, List<InetAddress>> dns) {
        return new WebPushEndpoint(host -> {
            var addresses = dns.get(host);
            if (addresses == null) {
                throw new UnknownHostException(host);
            }
            return addresses;
        });
    }
}
