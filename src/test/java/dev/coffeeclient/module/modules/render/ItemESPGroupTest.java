package dev.coffeeclient.module.modules.render;

import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.Random;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemESPGroupTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		// Unit tests have no data pack, so bind the item holders to empty components before making stacks.
		BuiltInRegistries.ITEM.listElements().filter(h -> !h.areComponentsBound())
			.forEach(h -> h.bindComponents(DataComponentMap.EMPTY));
	}

	@Test
	void similarGroupsSameItemAndName() {
		ItemESP esp = new ItemESP();
		ItemStack fresh = new ItemStack(Items.DIAMOND_SWORD);
		ItemStack worn = new ItemStack(Items.DIAMOND_SWORD);
		worn.setDamageValue(10);
		assertTrue(esp.sameGroup(fresh, worn));

		ItemStack named = new ItemStack(Items.DIAMOND_SWORD);
		named.set(DataComponents.CUSTOM_NAME, Component.literal("Lucky"));
		assertFalse(esp.sameGroup(fresh, named));
		assertFalse(esp.sameGroup(fresh, new ItemStack(Items.DIAMOND_PICKAXE)));
	}

	@Test
	void exactOnlyWhenSimilarGroupingIsOff() {
		ItemESP esp = new ItemESP();
		esp.groupSimilar.set(false);
		ItemStack fresh = new ItemStack(Items.DIAMOND_SWORD);
		ItemStack worn = new ItemStack(Items.DIAMOND_SWORD);
		worn.setDamageValue(10);
		assertFalse(esp.sameGroup(fresh, worn));
		assertTrue(esp.sameGroup(fresh, new ItemStack(Items.DIAMOND_SWORD)));
	}
	@Test
	void indexedMergingPreservesFirstMatchAtCellEdgesAndNegativeCoordinates() {
		ItemESP esp = new ItemESP();
		for (double radius : new double[]{0, 0.5, 1.5, 6}) {
			esp.merge.set(radius);
			var groups = esp.new Groups();
			var anchors = new ArrayList<Vec3>();
			var counts = new ArrayList<Integer>();
			var random = new Random(12);
			var stack = new ItemStack(Items.DIAMOND);
			for (int i = 0; i < 500; i++) {
				Vec3 pos = new Vec3(random.nextInt(81) / 2.0 - 20, random.nextInt(9) - 65, random.nextInt(81) / 2.0 - 20);
				groups.add(stack, pos, Vec3.ZERO, 0);
				int index = 0;
				while (index < anchors.size() && (radius == 0 || anchors.get(index).distanceTo(pos) > radius)) index++;
				if (index == anchors.size()) {
					anchors.add(pos);
					counts.add(0);
				}
				counts.set(index, counts.get(index) + 1);
			}
			assertEquals(anchors, groups.all.stream().map(g -> g.pos).toList());
			assertEquals(counts, groups.all.stream().map(g -> g.count).toList());
		}
	}
}
