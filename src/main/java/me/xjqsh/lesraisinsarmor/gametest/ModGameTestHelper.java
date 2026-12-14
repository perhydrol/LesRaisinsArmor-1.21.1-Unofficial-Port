package me.xjqsh.lesraisinsarmor.gametest;

import it.unimi.dsi.fastutil.objects.Object2LongArrayMap;
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;

/**
 * {@link GameTestHelper} with the assertions this mod's tests keep needing: capability-based
 * item and fluid access, block entity type checks, elapsed-time checks and numeric ranges.
 *
 * <p>Passed to test methods when they are collected by {@link ModTestFunction}.
 *
 * <p>Copied from Create's {@code CreateGameTestHelper} (MIT), stripped of Create-specific
 * contraption, gauge and tunnel helpers.
 */
public class ModGameTestHelper extends GameTestHelper {
    public static final int TICKS_PER_SECOND = 20;
    public static final int TEN_SECONDS = 10 * TICKS_PER_SECOND;
    public static final int FIFTEEN_SECONDS = 15 * TICKS_PER_SECOND;
    public static final int TWENTY_SECONDS = 20 * TICKS_PER_SECOND;
    public static final int THIRTY_SECONDS = 30 * TICKS_PER_SECOND;

    private ModGameTestHelper(GameTestInfo testInfo) {
        super(testInfo);
    }

    /**
     * Reuses the framework helper's test info. Vanilla's private {@code finalCheckAdded} flag always
     * starts false for a fresh test, so there is no state to carry over.
     */
    public static ModGameTestHelper of(GameTestHelper original) {
        return new ModGameTestHelper(original.testInfo);
    }

    // blocks

    /**
     * Reverse the {@link BlockStateProperties#FACING} property of the block at the given position.
     */
    public void flipBlock(BlockPos pos) {
        BlockState original = getBlockState(pos);
        if (!original.hasProperty(BlockStateProperties.FACING)) {
            fail("FACING property not in block: " + BuiltInRegistries.BLOCK.getKey(original.getBlock()));
        }
        Direction facing = original.getValue(BlockStateProperties.FACING);
        setBlock(pos, original.setValue(BlockStateProperties.FACING, facing.getOpposite()));
    }

    /**
     * Fail unless the lever at the given position is powered.
     */
    public void powerLever(BlockPos pos) {
        assertBlockPresent(Blocks.LEVER, pos);
        if (!getBlockState(pos).getValue(LeverBlock.POWERED)) {
            pullLever(pos);
        }
    }

    /**
     * Fail unless the lever at the given position is unpowered.
     */
    public void unpowerLever(BlockPos pos) {
        assertBlockPresent(Blocks.LEVER, pos);
        if (getBlockState(pos).getValue(LeverBlock.POWERED)) {
            pullLever(pos);
        }
    }

    // block entities

    /**
     * Get the block entity at the given position, failing if it is missing or has another type.
     */
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> T getBlockEntity(BlockEntityType<T> type, BlockPos pos) {
        BlockEntity blockEntity = getBlockEntity(pos);
        BlockEntityType<?> actualType = blockEntity == null ? null : blockEntity.getType();
        if (actualType != type) {
            String actualId = actualType == null
                    ? "null"
                    : String.valueOf(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(actualType));
            fail("Expected block entity at pos [%s] with type [%s], got [%s]"
                    .formatted(pos, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), actualId));
        }
        return (T) blockEntity;
    }

    // entities

    /**
     * Spawn an item entity at the given position with no velocity.
     */
    public ItemEntity spawnItem(BlockPos pos, ItemStack stack) {
        Vec3 spawn = Vec3.atCenterOf(absolutePos(pos));
        ServerLevel level = getLevel();
        ItemEntity item = new ItemEntity(level, spawn.x, spawn.y, spawn.z, stack, 0, 0, 0);
        level.addFreshEntity(item);
        return item;
    }

    /**
     * Spawn item entities for the given amount, splitting into several entities above the stack limit.
     */
    public void spawnItems(BlockPos pos, Item item, int amount) {
        while (amount > 0) {
            int toSpawn = Math.min(amount, item.getMaxStackSize(new ItemStack(item)));
            amount -= toSpawn;
            spawnItem(pos, new ItemStack(item, toSpawn));
        }
    }

    /**
     * Get the first entity of the given type inside the 1x1x1 area at the position.
     */
    public <T extends Entity> T getFirstEntity(EntityType<T> type, BlockPos pos) {
        List<T> entities = getEntitiesBetween(type, pos.north().east().above(), pos.south().west().below());
        if (entities.isEmpty()) {
            fail("No entities at pos: " + pos);
        }
        return entities.get(0);
    }

    /**
     * Get all entities of the given type between two positions, inclusive.
     */
    @SuppressWarnings("unchecked")
    public <T extends Entity> List<T> getEntitiesBetween(EntityType<T> type, BlockPos pos1, BlockPos pos2) {
        BoundingBox box = BoundingBox.fromCorners(absolutePos(pos1), absolutePos(pos2));
        List<? extends T> entities = getLevel().getEntities(type, entity -> box.isInside(entity.blockPosition()));
        return (List<T>) entities;
    }

    // transfer - fluids

    public IFluidHandler fluidStorageAt(BlockPos pos) {
        BlockEntity blockEntity = getBlockEntity(pos);
        if (blockEntity == null) {
            fail("BlockEntity not present");
        }
        IFluidHandler handler = blockEntity.getLevel()
                .getCapability(Capabilities.FluidHandler.BLOCK, blockEntity.getBlockPos(), null);
        if (handler == null) {
            fail("handler not present");
        }
        return handler;
    }

    /**
     * Get the fluid a tank allows to be extracted, which is what most assertions care about.
     */
    public FluidStack getTankContents(BlockPos tank) {
        return fluidStorageAt(tank).drain(Integer.MAX_VALUE, FluidAction.SIMULATE);
    }

    public long getTankCapacity(BlockPos pos) {
        IFluidHandler handler = fluidStorageAt(pos);
        long total = 0;
        for (int i = 0; i < handler.getTanks(); i++) {
            total += handler.getTankCapacity(i);
        }
        return total;
    }

    public long getFluidInTanks(BlockPos... tanks) {
        long total = 0;
        for (BlockPos tank : tanks) {
            total += getTankContents(tank).getAmount();
        }
        return total;
    }

    /**
     * Fail unless the tank holds exactly this fluid stack. The tank may hold more of the same fluid.
     */
    public void assertFluidPresent(FluidStack fluid, BlockPos pos) {
        FluidStack contained = getTankContents(pos);
        if (!FluidStack.isSameFluidSameComponents(fluid, contained)) {
            fail("Different fluids");
        }
        if (fluid.getAmount() != contained.getAmount()) {
            fail("Different amounts");
        }
    }

    public void assertTankEmpty(BlockPos pos) {
        assertFluidPresent(FluidStack.EMPTY, pos);
    }

    public void assertTanksEmpty(BlockPos... tanks) {
        for (BlockPos tank : tanks) {
            assertTankEmpty(tank);
        }
    }

    // transfer - items

    public IItemHandler itemStorageAt(BlockPos pos) {
        BlockEntity blockEntity = getBlockEntity(pos);
        if (blockEntity == null) {
            fail("BlockEntity not present");
        }
        IItemHandler handler = blockEntity.getLevel()
                .getCapability(Capabilities.ItemHandler.BLOCK, blockEntity.getBlockPos(), null);
        if (handler == null) {
            fail("handler not present");
        }
        return handler;
    }

    /**
     * Contained items and their totals. Not safe for NBT, but enough for assertions.
     */
    public Object2LongMap<Item> getItemContent(BlockPos pos) {
        IItemHandler handler = itemStorageAt(pos);
        Object2LongMap<Item> map = new Object2LongArrayMap<>();
        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack stack = handler.getStackInSlot(i);
            if (stack.isEmpty()) {
                continue;
            }
            Item item = stack.getItem();
            map.put(item, map.getLong(item) + stack.getCount());
        }
        return map;
    }

    public long getTotalItems(BlockPos pos) {
        IItemHandler storage = itemStorageAt(pos);
        long total = 0;
        for (int i = 0; i < storage.getSlots(); i++) {
            total += storage.getStackInSlot(i).getCount();
        }
        return total;
    }

    /**
     * Fail unless at least one of the given items is in the inventory.
     */
    public void assertAnyContained(BlockPos pos, Item... items) {
        IItemHandler handler = itemStorageAt(pos);
        for (int i = 0; i < handler.getSlots(); i++) {
            for (Item item : items) {
                if (handler.getStackInSlot(i).is(item)) {
                    return;
                }
            }
        }
        fail("No matching items " + Arrays.toString(items) + " found in handler at pos: " + pos);
    }

    /**
     * Fail unless the inventory contains all the given content.
     */
    public void assertContentPresent(Object2LongMap<Item> content, BlockPos pos) {
        IItemHandler handler = itemStorageAt(pos);
        Object2LongMap<Item> missing = new Object2LongArrayMap<>(content);
        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack stack = handler.getStackInSlot(i);
            if (stack.isEmpty()) {
                continue;
            }
            Item item = stack.getItem();
            long amount = missing.getLong(item) - stack.getCount();
            if (amount < 0) {
                amount = 0;
            }
            if (amount == 0) {
                missing.removeLong(item);
            } else {
                missing.put(item, amount);
            }
        }
        if (!missing.isEmpty()) {
            fail("Storage missing content: " + missing);
        }
    }

    public void assertContainersEmpty(List<BlockPos> positions) {
        for (BlockPos pos : positions) {
            assertContainerEmpty(pos);
        }
    }

    /**
     * Capability-based variant of the vanilla check, so modded containers also work.
     */
    @Override
    public void assertContainerEmpty(@NotNull BlockPos pos) {
        IItemHandler storage = itemStorageAt(pos);
        for (int i = 0; i < storage.getSlots(); i++) {
            if (!storage.getStackInSlot(i).isEmpty()) {
                fail("Storage not empty");
            }
        }
    }

    public void assertContainerContains(BlockPos pos, ItemLike item) {
        assertContainerContains(pos, item.asItem());
    }

    /**
     * Capability-based variant of the vanilla check, so modded containers also work.
     */
    @Override
    public void assertContainerContains(@NotNull BlockPos pos, @NotNull Item item) {
        assertContainerContains(pos, new ItemStack(item));
    }

    /**
     * Fail unless the inventory holds at least this stack. It may hold more.
     */
    public void assertContainerContains(BlockPos pos, ItemStack item) {
        IItemHandler storage = itemStorageAt(pos);
        int remaining = item.getCount();
        for (int i = 0; i < storage.getSlots() && remaining > 0; i++) {
            ItemStack stack = storage.getStackInSlot(i);
            if (ItemStack.isSameItemSameComponents(stack, item)) {
                remaining -= stack.getCount();
            }
        }
        if (remaining > 0) {
            fail("item not present: " + item);
        }
    }

    // time

    /**
     * Fail until the given number of seconds has passed since test start.
     */
    public void assertSecondsPassed(int seconds) {
        if (getTick() < (long) seconds * TICKS_PER_SECOND) {
            fail("Waiting for %s seconds to pass".formatted(seconds));
        }
    }

    /**
     * Run an action once the given number of seconds has passed.
     */
    public void whenSecondsPassed(int seconds, Runnable run) {
        runAfterDelay((long) seconds * TICKS_PER_SECOND, run);
    }

    // numbers

    /**
     * Fail unless the value is within 1 of the expected value.
     */
    public void assertCloseEnoughTo(double value, double expected) {
        assertInRange(value, expected - 1, expected + 1);
    }

    public void assertInRange(double value, double min, double max) {
        if (value < min) {
            fail("Value %s below expected min of %s".formatted(value, min));
        }
        if (value > max) {
            fail("Value %s greater than expected max of %s".formatted(value, max));
        }
    }

    // misc

    @Contract("_->fail")
    @Override
    public void fail(@NotNull String exceptionMessage) {
        super.fail(exceptionMessage);
    }

    /**
     * Positions along one axis, spaced evenly, starting at the origin.
     */
    public static BlockPos[] rowAlongAxis(Direction.Axis axis, BlockPos origin, int count, int spacing) {
        BlockPos[] positions = new BlockPos[count];
        for (int i = 0; i < count; i++) {
            positions[i] = origin.relative(axis, i * spacing);
        }
        return positions;
    }
}
