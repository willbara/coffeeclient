package dev.coffeeclient.profile;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProfileServerTest {
	@Test
	void rootDomainDropsSubdomainsAndPort() {
		assertEquals("example.com", ProfileManager.rootDomain("Play.Example.com:25565"));
		assertEquals("example.com", ProfileManager.rootDomain("example.com"));
		assertEquals("localhost", ProfileManager.rootDomain("localhost"));
		assertEquals("10.0.0.5", ProfileManager.rootDomain("10.0.0.5:25565"));
	}
	@Test
	void differentRegistrableDomainsStaySeparate() {
		assertEquals("example.co.uk", ProfileManager.rootDomain("Play.Example.Co.Uk.:25565"));
		assertEquals("unrelated.co.uk", ProfileManager.rootDomain("unrelated.co.uk"));
		assertEquals("2001:db8::1", ProfileManager.rootDomain("[2001:db8::1]:25565"));
	}
}
