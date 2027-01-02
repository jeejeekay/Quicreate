package IGoByJake.quicreate.turbine;

import IGoByJake.quicreate.boss.entity.Mote;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.capability.IFluidHandler;

import java.util.List;

/**
 * The turbine itself, in its front block. It runs at a level from 0 to {@link #MAX}, like a boiler of Create's: whichever there is less of decides,
 * fuel flowing in or heat taken away.
 * <p>
 * Both are read off what has piled up. The fuller the tank, the more fuel it burns, so it settles by itself at what the pipe brings. The hotter the
 * plate, the less it dares to, so it settles at what the heat pipes carry off. Nothing ever blows up: without any heat pipe it only idles.
 */
public class TurbineBlockEntity extends GeneratingKineticBlockEntity {
    public static final int MAX = 18;
    /** At the highest power: stress units and rpm with fuel (cryo fuel gives twice of both), mB burned a tick, heat given off a second. */
    public static final float CAPACITY = 32768, BURNS = 1, HEATS = 900;
    /** So much in the tank lets it burn at full rate; and the plate's heat at which it begins to hold back, and at which it only idles. */
    static final int PLENTY = 250;
    static final float WARM = 2000, HOT = 6000;

    private int power, fuel, cooling;
    private boolean cryo;
    private float burned;
    /** What is seen of the power, on its way to it. Client only. */
    private float seen, seenBefore;

    public TurbineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public int turbineLevel() {
        return power;
    }

    public boolean cryo() {
        return cryo;
    }

    public float seen(float partial) {
        return Mth.lerp(partial, seenBefore, seen) / MAX;
    }

    private BlockPos at(TurbineBlock.Part part) {
        return TurbineBlock.part(worldPosition, getBlockState(), part);
    }

    // ---------------------------------------------------------------- running

    @Override
    public void tick() {
        super.tick();
        if (level == null) return;
        if (level.isClientSide) {
            seenBefore = seen;
            seen += Mth.clamp(power - seen, -0.4F, 0.4F);
            if (seen > 0.5F) sparks();
            return;
        }
        if (!(level.getBlockEntity(at(TurbineBlock.Part.MIDDLE)) instanceof TurbineFuelBlockEntity in) || !(level.getBlockEntity(at(TurbineBlock.Part.BACK)) instanceof TurbineHeatBlockEntity out)) return;
        float part = power / (float) MAX;
        burned += BURNS * part;
        if (burned >= 1) {
            in.tank.drain((int) burned, IFluidHandler.FluidAction.EXECUTE);
            burned -= (int) burned;
        }
        // the plate cools a little by itself, which is what the lowest power gives off
        float heat = out.getHeat() + (HEATS * part - HEATS / MAX) / 20;
        if (power > 0 || out.getHeat() > 0) out.setHeat(Mth.clamp(heat, 0, Math.max(HOT, out.getHeat())));
        if (level.getGameTime() % 10 == 0) govern(in, out);
    }

    private void govern(TurbineFuelBlockEntity in, TurbineHeatBlockEntity out) {
        int oldFuel = fuel, oldCooling = cooling, oldLevel = power;
        boolean oldCryo = cryo;
        int amount = in.tank.getFluidAmount();
        fuel = amount == 0 ? 0 : Mth.clamp(Mth.ceil(MAX * amount / (float) PLENTY), 1, MAX);
        cooling = Mth.clamp(Mth.ceil(MAX * (HOT - out.getHeat()) / (HOT - WARM)), 1, MAX);
        if (amount > 0) cryo = in.tank.getFluid().getFluid().is(TurbineFuelBlockEntity.CRYO);
        int want = Math.min(fuel, cooling);
        // one step at a time, so it runs up and down; and not to and fro between two neighbours
        if (fuel == 0) power = Math.max(0, power - 2);
        else if (want != power && (want == MAX || power == 0 || Math.abs(want - power) > 1)) power += Integer.signum(want - power);
        if (power != oldLevel || cryo != oldCryo) {
            updateGeneratedRotation();
            BlockPos back = at(TurbineBlock.Part.BACK);
            BlockState s = level.getBlockState(back);
            if (s.getValue(TurbineBlock.LIT) != power > 0) level.setBlock(back, s.setValue(TurbineBlock.LIT, power > 0), 3);
        }
        if (power != oldLevel || cryo != oldCryo || fuel != oldFuel || cooling != oldCooling) {
            setChanged();
            sendData();
        }
    }

    /** Create's steam engine goes in four steps to 64 rpm; so does this, and with cryo fuel at twice that. */
    private int rpm() {
        if (power == 0) return 0;
        int step = power == MAX ? 4 : 1 + Math.min(2, power * 4 / MAX);
        return 16 * step * (cryo ? 2 : 1);
    }

    private float capacity() {
        return CAPACITY * (cryo ? 2 : 1) * power / MAX;
    }

    @Override
    public float getGeneratedSpeed() {
        return convertToDirection(rpm(), getBlockState().getValue(TurbineBlock.HORIZONTAL_FACING));
    }

    @Override
    public float calculateAddedStressCapacity() {
        lastCapacityProvided = power == 0 ? 0 : capacity() / rpm();
        return lastCapacityProvided;
    }

    // ---------------------------------------------------------------- what is seen

    /** Squares flung off the plate, all round. */
    private void sparks() {
        RandomSource r = level.random;
        float part = seen / MAX;
        if (r.nextFloat() > 0.25F + part * 0.75F) return;
        Direction back = getBlockState().getValue(TurbineBlock.HORIZONTAL_FACING).getOpposite();
        int[] colours = cryo ? new int[]{0xA0E4FF, 0x6CC4FF, 0x4A98F0} : new int[]{0xFFD45A, 0xFFAE3A, 0xFF8030};
        for (int i = 0; i < (part > 0.6F ? 2 : 1); i++) {
            double a = r.nextDouble() * Math.PI * 2, wide = 0.2 + 0.25 * part, side = Math.cos(a), up = Math.sin(a), speed = (0.04 + 0.08 * r.nextDouble()) * (0.4 + part);
            Vec3 across = Vec3.atLowerCornerOf(back.getClockWise().getNormal()), along = Vec3.atLowerCornerOf(back.getNormal());
            Vec3 p = Vec3.atCenterOf(worldPosition).add(along.scale(2.24)).add(across.scale(side * wide)).add(0, up * wide, 0);
            Vec3 v = across.scale(side * speed).add(0, up * speed + 0.015, 0).subtract(along.scale(0.02 + 0.05 * r.nextDouble()));
            level.addParticle(new Mote(colours[r.nextInt(3)], 0.55F + 0.35F * part, 7), p.x, p.y, p.z, v.x, v.y, v.z);
        }
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return new AABB(worldPosition).minmax(new AABB(at(TurbineBlock.Part.BACK))).inflate(0.5);
    }

    private static MutableComponent bars(int n, ChatFormatting colour) {
        return Component.literal("|".repeat(Math.max(0, n))).withStyle(colour);
    }

    /** One line as Create's boiler has them: name, dots, bars; bright where it is held back, red what the other one could do more. */
    private static Component line(String name, int value, int least, int most) {
        return Component.literal("     ").append(Component.translatable("goggles.quicreate.turbine." + name).withStyle(ChatFormatting.GRAY))
                .append(Component.translatable("goggles.quicreate.turbine." + name + "_dots").withStyle(ChatFormatting.DARK_GRAY))
                .append(bars(least - 1, ChatFormatting.DARK_GREEN)).append(bars(Math.min(1, least), ChatFormatting.GREEN)).append(bars(value - least, ChatFormatting.DARK_GREEN))
                .append(bars(most - value, ChatFormatting.DARK_RED)).append(bars(MAX - most, ChatFormatting.DARK_GRAY));
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        MutableComponent state = power == 0 ? Component.translatable("create.boiler.idle") : power == MAX ? Component.translatable("create.boiler.max_lvl") : Component.translatable("create.boiler.lvl", power);
        int least = Math.min(fuel, cooling), most = Math.max(fuel, cooling);
        tooltip.add(Component.literal("    ").append(Component.translatable("goggles.quicreate.turbine.status", state.withStyle(ChatFormatting.GREEN))));
        tooltip.add(line("fuel", fuel, least, most));
        tooltip.add(line("cooling", cooling, least, most));
        if (power == 0) return true;
        tooltip.add(Component.empty());
        tooltip.add(Component.literal("    ").append(Component.translatable("create.tooltip.capacityProvided").withStyle(ChatFormatting.GRAY)));
        tooltip.add(Component.literal("     ").append(Component.literal(String.format("%,d", (int) capacity())).append(Component.translatable("create.generic.unit.stress")).withStyle(ChatFormatting.AQUA))
                .append(Component.translatable("goggles.quicreate.turbine.speed", rpm()).withStyle(ChatFormatting.DARK_GRAY)));
        return true;
    }

    // ---------------------------------------------------------------- kept and sent

    @Override
    protected void write(CompoundTag tag, boolean clientPacket) {
        super.write(tag, clientPacket);
        tag.putInt("Level", power);
        tag.putInt("FuelBars", fuel);
        tag.putInt("CoolingBars", cooling);
        tag.putBoolean("Cryo", cryo);
        tag.putFloat("Burned", burned);
    }

    @Override
    protected void read(CompoundTag tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        power = tag.getInt("Level");
        fuel = tag.getInt("FuelBars");
        cooling = tag.getInt("CoolingBars");
        cryo = tag.getBoolean("Cryo");
        burned = tag.getFloat("Burned");
    }
}
