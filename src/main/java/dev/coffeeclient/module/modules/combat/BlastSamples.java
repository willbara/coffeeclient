package dev.coffeeclient.module.modules.combat;

import dev.coffeeclient.util.CrystalTracker;
import dev.coffeeclient.util.Damage;
import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Detached blast-ray work for one placement pass. No world, module or entity references escape. */
final class BlastSamples {
	record Base(BlockPos pos, boolean support) {}
	record Body(int id, AABB box) {}
	record Sample(BlockPos base, boolean support, Int2FloatOpenHashMap exposures) {
		float exposure(int id) {
			return exposures.getOrDefault(id, Float.NaN);
		}
	}

	private final List<Base> bases;
	private final List<Body> bodies;
	private final VoxelShape[] shapes;
	private final BlockPos min;
	private final int width, height, depth;

	private BlastSamples(List<Base> bases, List<Body> bodies, BlockPos min, int width, int height, int depth) {
		this.bases = List.copyOf(bases);
		this.bodies = List.copyOf(bodies);
		this.min = min;
		this.width = width;
		this.height = height;
		this.depth = depth;
		this.shapes = new VoxelShape[width * height * depth];
	}

	/** Fall back to the synchronous pass for unusually large or widely separated targets. */
	static @Nullable BlastSamples capture(BlockGetter world, List<Base> bases, List<Body> bodies) {
		AABB bounds = bodies.getFirst().box();
		for (Body body : bodies) bounds = bounds.minmax(body.box());
		for (Base base : bases) bounds = bounds.minmax(new AABB(base.pos()));
		bounds = bounds.inflate(1);
		BlockPos min = BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ);
		BlockPos max = BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ);
		int w = max.getX() - min.getX() + 1, h = max.getY() - min.getY() + 1, d = max.getZ() - min.getZ() + 1;
		if ((long) w * h * d > 16384 || (long) bases.size() * bodies.size() > 4096) return null;
		BlastSamples job = new BlastSamples(bases, bodies, min, w, h, d);
		for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
			job.shapes[job.index(pos)] = world.getBlockState(pos).getCollisionShape(world, pos);
		}
		return job;
	}

	private int index(BlockPos pos) {
		int x = pos.getX() - min.getX(), y = pos.getY() - min.getY(), z = pos.getZ() - min.getZ();
		if (x < 0 || y < 0 || z < 0 || x >= width || y >= height || z >= depth) return -1;
		return (z * height + y) * width + x;
	}

	List<Sample> compute() {
		List<Sample> results = new ArrayList<>(bases.size());
		for (Base base : bases) {
			Vec3 center = CrystalTracker.center(base.pos());
			Function<BlockPos, VoxelShape> view = pos -> {
				if (base.support() && base.pos().equals(pos)) return Shapes.block();
				int index = index(pos);
				return index < 0 ? Shapes.block() : shapes[index];
			};
			Int2FloatOpenHashMap exposures = new Int2FloatOpenHashMap(bodies.size());
			for (Body body : bodies) exposures.put(body.id(), Damage.sampleExposure(center, body.box(), view));
			results.add(new Sample(base.pos(), base.support(), exposures));
		}
		return results;
	}
}
