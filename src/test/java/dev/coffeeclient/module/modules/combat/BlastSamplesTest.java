package dev.coffeeclient.module.modules.combat;

import dev.coffeeclient.util.CrystalTracker;
import dev.coffeeclient.util.Damage;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;

class BlastSamplesTest {
	@Test
	void detachedRaysMatchLiveGeometryWithAndWithoutSupport() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		var base = new BlockPos(-10, -20, -30);
		var center = CrystalTracker.center(base);
		var body = new AABB(-9.8, -21, -29.8, -9.2, -20.1, -29.2);
		var world = new Damage.View(EmptyBlockGetter.INSTANCE, base.above(2), Blocks.STONE.defaultBlockState());
		var batch = BlastSamples.capture(world,
			List.of(new BlastSamples.Base(base, false), new BlastSamples.Base(base, true)),
			List.of(new BlastSamples.Body(123, body)));
		assertNotNull(batch);
		var results = CompletableFuture.supplyAsync(batch::compute).join();
		float clear = Damage.exposure(center, body, world);
		float blocked = Damage.exposure(center, body, Damage.View.obsidian(world, base));
		assertTrue(clear > blocked);
		assertEquals(clear, results.getFirst().exposure(123));
		assertEquals(blocked, results.getLast().exposure(123));
		assertTrue(Float.isNaN(results.getFirst().exposure(456)));
	}
}
