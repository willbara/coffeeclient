package dev.coffeeclient.module;

import dev.coffeeclient.core.EventBus;
import dev.coffeeclient.core.Events;
import dev.coffeeclient.util.CombatTick;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InventoryPriorityTest {
	private static final class Tiered extends Module {
		private final CombatTick.Tier tier;

		Tiered(String name, CombatTick.Tier tier) {
			super(name, Category.MISC, "test");
			this.tier = tier;
		}

		@Override
		public CombatTick.Tier inventoryTier() {
			return tier;
		}
	}

	private final EventBus bus = new EventBus();
	private final Tiered totem = new Tiered("Totem", CombatTick.Tier.CRITICAL);
	private final Tiered eat = new Tiered("Eat", CombatTick.Tier.SUSTAIN);
	private final Tiered aura = new Tiered("Aura", CombatTick.Tier.COMBAT);
	private final Tiered weapon = new Tiered("Weapon", CombatTick.Tier.COMBAT);
	private final Tiered tool = new Tiered("Tool", CombatTick.Tier.UTILITY);

	@BeforeEach
	void setUp() {
		Module.bindClientThread();
		CombatTick.init(bus);
		// Claims are static: let any left by an earlier test's modules run out.
		for (int i = 0; i < 3; i++) tick();
	}

	private boolean as(Module m, CombatTick.Kind kind, boolean claim) {
		Module was = Module.enter(m);
		try {
			return CombatTick.mayUse(kind, claim);
		} finally {
			Module.exit(was);
		}
	}

	private void tick() {
		bus.post(new Events.Tick(null));
	}

	@Test
	void outsideAModuleNothingIsHeldBack() {
		assertTrue(as(eat, CombatTick.Kind.HOTBAR, true));
		assertNull(Module.acting());
		assertTrue(CombatTick.mayUse(CombatTick.Kind.HOTBAR, true));
	}

	@Test
	void higherTierTakesOverLowerAndEqualWait() {
		assertTrue(as(tool, CombatTick.Kind.HOTBAR, true));
		assertTrue(as(aura, CombatTick.Kind.HOTBAR, true));
		assertFalse(as(tool, CombatTick.Kind.HOTBAR, true));
		assertFalse(as(weapon, CombatTick.Kind.HOTBAR, true));
		assertTrue(as(eat, CombatTick.Kind.HOTBAR, true));
		assertFalse(as(aura, CombatTick.Kind.HOTBAR, true));
	}

	@Test
	void silentChecksYieldButNeverClaim() {
		assertTrue(as(aura, CombatTick.Kind.HOTBAR, false));
		// Nothing was taken, so an equal tier may still claim.
		assertTrue(as(weapon, CombatTick.Kind.HOTBAR, true));
		assertFalse(as(aura, CombatTick.Kind.HOTBAR, false));
		assertTrue(as(totem, CombatTick.Kind.HOTBAR, false));
	}

	@Test
	void kindsAreIndependent() {
		assertTrue(as(totem, CombatTick.Kind.OFFHAND, true));
		assertTrue(as(tool, CombatTick.Kind.HOTBAR, true));
		assertTrue(as(tool, CombatTick.Kind.INVENTORY, true));
		assertFalse(as(aura, CombatTick.Kind.OFFHAND, true));
	}

	@Test
	void aHoldEndsWhenItIsNoLongerRenewed() {
		assertTrue(as(eat, CombatTick.Kind.HOTBAR, true));
		tick();
		assertFalse(as(tool, CombatTick.Kind.HOTBAR, true));
		tick();
		assertTrue(as(tool, CombatTick.Kind.HOTBAR, true));
	}

	@Test
	void deferredActionsRunAsTheirModule() {
		Runnable[] seen = new Runnable[1];
		Module[] ran = new Module[1];
		Module was = Module.enter(aura);
		try {
			seen[0] = Module.bindActing(() -> ran[0] = Module.acting());
		} finally {
			Module.exit(was);
		}
		assertNull(Module.acting());
		seen[0].run();
		assertSame(aura, ran[0]);
		assertNull(Module.acting());
	}
}
