package com.github.kr328.clash.service;

import java.util.Arrays;
import java.util.Collections;

public final class CustomDirectRulesTest {
    public static void main(String[] args) {
        String original = "proxies: []\nrules:\n  - MATCH,Proxy\n";
        check(CustomDirectRules.parseBatch("- DOMAIN-SUFFIX,oray.net,DIRECT\n- IP-CIDR,47.103.22.104/32,DIRECT\nDOMAIN,example.com").equals(Arrays.asList("DOMAIN-SUFFIX,oray.net", "IP-CIDR,47.103.22.104/32", "DOMAIN,example.com")));
        check(CustomDirectRules.parseBatch("  \\- DOMAIN-SUFFIX,oray.com,DIRECT\\\r\n\n- DOMAIN-SUFFIX,oray.com,DIRECT").equals(Arrays.asList("DOMAIN-SUFFIX,oray.com")));
        expectFailure(() -> CustomDirectRules.parseBatch("DOMAIN,good.com\nDOMAIN,wrong.com,PROXY"));
        expectFailure(() -> CustomDirectRules.parseBatch("DOMAIN,good.com\nIP-CIDR,999.1.2.3/32,DIRECT"));
        String actual = CustomDirectRules.prepend(original, Arrays.asList("DOMAIN-SUFFIX,oray.com", "IP-CIDR,47.103.22.104/32"));
        check(actual.contains("rules:\n  - DOMAIN-SUFFIX,oray.com,DIRECT\n  - IP-CIDR,47.103.22.104/32,DIRECT\n  - MATCH,Proxy"));
        check(CustomDirectRules.prepend(original, Collections.emptyList()).equals(original));
        expectFailure(() -> CustomDirectRules.prepend(original, Arrays.asList("DOMAIN-SUFFIX,oray.com\n  - MATCH,DIRECT")));
        check(CustomDirectRules.prepend("rules:\n- MATCH,Proxy\n", Arrays.asList("DOMAIN,example.com")).contains("rules:\n- DOMAIN,example.com,DIRECT\n- MATCH,Proxy"));
        check(CustomDirectRules.prepend("rules:\n  # existing rules\n\n  - MATCH,Proxy\n", Arrays.asList("DOMAIN,example.com")).contains("- DOMAIN,example.com,DIRECT"));
        expectFailure(() -> CustomDirectRules.prepend(original, Arrays.asList("DOMAIN,foo..com")));
        expectFailure(() -> CustomDirectRules.prepend("rules: [MATCH,Proxy]\n", Arrays.asList("DOMAIN,example.com")));
        expectFailure(() -> CustomDirectRules.prepend("proxies: []\n", Arrays.asList("DOMAIN,example.com")));
    }
    private static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    private static void expectFailure(Runnable action) { try { action.run(); throw new AssertionError(); } catch (IllegalArgumentException expected) {} }
}
